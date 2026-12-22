package dev.livingvillages;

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

/** Последовательно расчищает растительность, срезает выступы и подсыпает открытые ямы. */
final class ResidentTerrain extends ResidentTask {
    private static final int CLEARANCE = 20;
    private static final int SCAN_PER_TICK = 128;
    private enum Phase { TREES, CUT, FILL }

    private record Volume(BlockPos min, BlockPos max) {
        boolean contains(BlockPos pos) {
            return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
        }

        private int width() { return max.getX() - min.getX() + 1; }
        private long layer() { return (long)width() * (max.getZ() - min.getZ() + 1); }
        long cells() { return layer() * (max.getY() - min.getY() + 1); }

        BlockPos at(long index, boolean descending) {
            int height = (int)(index / layer());
            return new BlockPos(min.getX() + (int)(index % width()),
                descending ? max.getY() - height : min.getY() + height,
                min.getZ() + (int)(index % layer() / width()));
        }
    }

    private final Volume above;
    private final Volume fill;
    private final Predicate<BlockPos> allowed;
    private Phase phase = Phase.TREES;
    private long cursor;
    private ResidentWork work;
    private long workUntil;

    private ResidentTerrain(Volume above, Volume fill, Predicate<BlockPos> allowed) {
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
        if (x > Integer.MAX_VALUE || z > Integer.MAX_VALUE || top > Integer.MAX_VALUE || bottom < Integer.MIN_VALUE) return null;
        var last = new BlockPos((int)x, (int)top, (int)z);
        var base = first.atY((int)bottom);
        if (level.isOutsideBuildHeight(base) || level.isOutsideBuildHeight(last)
            || !level.getWorldBorder().isWithinBounds(base) || !level.getWorldBorder().isWithinBounds(last)) return null;
        return new ResidentTerrain(new Volume(first, last), grade ? new Volume(base, last.atY(first.getY() - 1)) : null, allowed);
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
            if (cursor >= volume.cells()) {
                if (!nextPhase()) return false;
                continue;
            }
            var pos = volume.at(cursor, phase == Phase.CUT);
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
                cell -> volume.contains(cell) && allowed.test(cell));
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
        for (int y = pos.getY(); y < above.min().getY(); y++) {
            var cell = pos.atY(y);
            if (!Territory.replaceable(level, cell) || !level.getFluidState(cell).isEmpty()) return false;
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
