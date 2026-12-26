package dev.livingvillages.resident.action;

import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.math.geometry.bounds.Bounds3Int;
import dev.livingvillages.math.vector.Vector3Int;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.village.Plots;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/// Последовательно расчищает растительность, срезает выступы и подсыпает открытые ямы.
final class ResidentTerrain extends ResidentTask {
    private static final int CLEARANCE = 20;
    private static final int SCAN_PER_TICK = 128;
    private enum Phase {
        /// Поиск и удаление деревьев.
        TREES,
        /// Снятие выступов и расчистка.
        CUT,
        /// Подсыпка открытых ям.
        FILL
    }

    private final Bounds3Int above;
    private final Bounds3Int fill;
    private final Predicate<BlockPos> allowed;
    private Phase phase = Phase.TREES;
    private long cursor;
    private ResidentWork work;
    private long workUntil;

    private ResidentTerrain(Bounds3Int above, Bounds3Int fill, Predicate<BlockPos> allowed) {
        this.above = above;
        this.fill = fill;
        this.allowed = allowed;
    }

    static ResidentTerrain create(ServerLevel level, Vec3 point, Vec3 size, boolean grade) {
        return create(level, point, size, grade, pos -> true);
    }

    static ResidentTerrain create(ServerLevel level, Vec3 point, Vec3 size, boolean grade, Predicate<BlockPos> allowed) {
        if (!dimension(size.x) || !dimension(size.y) || !dimension(size.z)) return null;
        var first = BlockPos.containing(point);
        long x = first.getX() + (long)Math.ceil(size.x) - 1;
        long z = first.getZ() + (long)Math.ceil(size.z) - 1;
        long top = first.getY() + (grade ? CLEARANCE : (long)Math.ceil(size.y)) - 1;
        long bottom = grade ? first.getY() - (long)Math.ceil(size.y) : first.getY();
        if (x >= Integer.MAX_VALUE || z >= Integer.MAX_VALUE || top >= Integer.MAX_VALUE || bottom < Integer.MIN_VALUE) return null;
        var last = new BlockPos((int)x, (int)top, (int)z);
        var base = first.atY((int)bottom);
        if (level.isOutsideBuildHeight(base) || level.isOutsideBuildHeight(last)
            || !level.getWorldBorder().isWithinBounds(base) || !level.getWorldBorder().isWithinBounds(last)) return null;
        var upper = new Vector3Int(last.getX() + 1, last.getY() + 1, last.getZ() + 1);
        var above = new Bounds3Int(coordinates(first), upper);
        var fill = grade ? new Bounds3Int(coordinates(base), new Vector3Int(upper.x(), first.getY(), upper.z())) : null;
        return new ResidentTerrain(above, fill, allowed);
    }

    private static Vector3Int coordinates(BlockPos pos) {
        return new Vector3Int(pos.getX(), pos.getY(), pos.getZ());
    }

    private static boolean dimension(double value) { return value > 0 && value <= Integer.MAX_VALUE; }

    @Override
    boolean advance(Villager worker, ServerLevel level, CompoundTag home) {
        if (work != null) {
            if (level.getGameTime() < workUntil && work.advance(worker, level, home)) return true;
            work.finish(level);
            work = null;
        }
        var plots = Plots.of(level);
        for (int i = 0; i < SCAN_PER_TICK; i++) {
            var volume = phase == Phase.FILL ? fill : above;
            if (cursor >= volume.volume()) {
                if (!nextPhase()) return false;
                continue;
            }
            var cell = volume.cellAt(cursor, phase == Phase.CUT);
            var pos = new BlockPos(cell.x(), cell.y(), cell.z());
            if (!ResidentWork.usable(worker, level, plots, pos) || !allowed.test(pos)) {
                cursor++;
                continue;
            }
            var state = level.getBlockState(pos);
            var kind = select(level, pos, state);
            if (kind == ResidentWork.Kind.PLACE && worker.getInventory().countItem(Blocks.DIRT.asItem()) == 0) {
                Activity.set(home, "waiting_dirt");
                return true;
            }
            cursor++;
            if (kind == null) continue;
            work = new ResidentWork(kind, pos, kind == ResidentWork.Kind.PLACE ? Blocks.DIRT : null,
                target -> volume.contains(coordinates(target)) && allowed.test(target));
            workUntil = level.getGameTime() + (kind == ResidentWork.Kind.TREE ? 4800 : 2400);
            return true;
        }
        Activity.set(home, "searching");
        return true;
    }

    private ResidentWork.Kind select(ServerLevel level, BlockPos pos, BlockState state) {
        return switch (phase) {
            case TREES -> state.is(BlockTags.LOGS) && TreeSurvey.standingTree(level, pos) ? ResidentWork.Kind.TREE : null;
            case CUT -> {
                if (!ResidentWork.breakable(level, pos, state) || !state.getFluidState().isEmpty()) yield null;
                if (fill == null && !vegetation(state)) yield null;
                yield fill != null && Groundwork.dirtLike(state) ? ResidentWork.Kind.CUT_SOIL : ResidentWork.Kind.BREAK;
            }
            case FILL -> openHole(level, pos) ? ResidentWork.Kind.PLACE : null;
        };
    }

    private static boolean vegetation(BlockState state) {
        return SiteClearance.vegetation(state) || state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS)
            || state.is(BlockTags.CROPS) || state.is(Blocks.SNOW_BLOCK);
    }

    private boolean openHole(ServerLevel level, BlockPos pos) {
        var support = pos.below();
        if (!level.getBlockState(support).isFaceSturdy(level, support, Direction.UP)) return false;
        for (int y = pos.getY(); y < above.min().y(); y++) {
            var cell = pos.atY(y);
            if (!TerrainSurface.replaceable(level, cell) || !level.getFluidState(cell).isEmpty()) return false;
        }
        return true;
    }

    private boolean nextPhase() {
        cursor = 0;
        if (phase == Phase.TREES) phase = Phase.CUT;
        else if (phase == Phase.CUT && fill != null) phase = Phase.FILL;
        else return false;
        return true;
    }

    @Override
    void finish(ServerLevel level) {
        if (work != null) work.finish(level);
    }
}
