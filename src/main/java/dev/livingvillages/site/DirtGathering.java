package dev.livingvillages.site;

import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.math.geometry.SquareSpiral;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/// Ищет открытый грунт по спирали от центра участка, не загружая чанки и не затрагивая участки.
public final class DirtGathering {
    private static final int RANGE = 32;
    private static final int SIDE = RANGE * 2 + 1;

    static boolean needed(Villager worker, ServerLevel level, CompoundTag data, int remaining) {
        int held = worker.getInventory().countItem(Blocks.DIRT.asItem());
        if (held == 0) data.putInt("dirtBatch", Math.min(remaining, 8));
        if (held >= data.getIntOr("dirtBatch", 0) || held > 0 && level.getGameTime() < data.getLongOr("dirtRetry", 0)) {
            data.remove("dirtBatch");
            reset(data);
            return false;
        }
        return true;
    }

    /// Очищает состояние завершённого поиска и добычи грунта.
    /// @param data Состояние жителя.
    public static void finish(CompoundTag data) {
        reset(data);
        data.remove("dirtBatch");
        data.remove("dirtScan");
        data.remove("dirtRetry");
        data.remove("dirtFlat");
        data.remove("dirtPit");
        data.remove("dugDirtColumns");
    }

    static void advance(Villager worker, ServerLevel level, CompoundTag data, Territory area, long ticks) {
        advance(worker, level, data, area, PlotLayout.of(data).at(4, 0, 4), worker.getInventory(), ticks);
    }

    /// Продолжает поиск и добычу грунта для выравнивания или запасов.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @param area Рабочая зона, ограничивающая подход.
    /// @param center Центр поиска в блоках мира.
    /// @param destination Контейнер, в который поступает добытый грунт.
    /// @param ticks Число игровых тактов, выделенных на работу.
    /// @return true, если добыт и сохранён очередной блок грунта.
    public static boolean advance(Villager worker, ServerLevel level, CompoundTag data, Territory area, BlockPos center,
                        Container destination, long ticks) {
        long now = level.getGameTime();
        if (now < data.getLongOr("dirtRetry", 0)) {
            Activity.set(data, "waiting_dirt");
            return false;
        }
        data.remove("blocked");
        if (HomeEntry.leave(worker, level, data)) {
            data.remove("dirtScan");
            Activity.set(data, "walking");
            return false;
        }
        Activity.set(data, "finding_dirt");
        if (!Territory.enter(worker, level, center)) return false;
        if (!data.contains("dirtSource")) {
            find(worker, level, data, area, center);
            return false;
        }
        var pos = BlockPos.of(data.getLongOr("dirtSource", 0));
        if (!usable(level, data, pos) || now > data.getLongOr("dirtUntil", 0)
            || !Plots.of(level).claim(worker.getUUID(), pos, now)) {
            reset(data);
            return false;
        }
        var clearance = new AABB(pos.above());
        if (!DryRoute.approach(worker, level, area, pos, clearance)) return false;
        if (!level.getEntitiesOfClass(LivingEntity.class, clearance, LivingEntity::isAlive).isEmpty()) return false;
        var removal = new BlockRemoval(worker, data, pos, level.getBlockState(pos));
        if (!removal.ready("digDirt", ticks, 2000)) return false;
        var result = removal.collect(destination, java.util.List.of(new ItemStack(Blocks.DIRT)), Block.UPDATE_ALL);
        if (result == BlockRemoval.Result.FULL) {
            data.putString("blocked", "full");
            return false;
        }
        if (result == BlockRemoval.Result.REMOVED) {
            long[] dug = data.getLongArray("dugDirtColumns").orElseGet(() -> new long[0]);
            dug = java.util.Arrays.copyOf(dug, dug.length + 1);
            dug[dug.length - 1] = pos.atY(0).asLong();
            data.putLongArray("dugDirtColumns", dug);
            data.remove("blocked");
            if (data.getBooleanOr("dirtFlat", false)) {
                if (!data.contains("dirtPit")) data.putLong("dirtPit", pos.asLong());
                data.remove("dirtScan");
            }
        }
        reset(data);
        return result == BlockRemoval.Result.REMOVED;
    }

    private static void reset(CompoundTag data) {
        data.remove("dirtSource");
        data.remove("digDirt");
        data.remove("dirtUntil");
    }

    private static boolean usable(ServerLevel level, CompoundTag data, BlockPos pos) {
        if (data.contains("gradeSeed")) {
            var seed = BlockPos.of(data.getLongOr("gradeSeed", 0));
            if (seed.atY(pos.getY()).distSqr(pos) <= 2) return false;
        }
        var plots = Plots.of(level);
        if (!level.isLoaded(pos) || !Groundwork.soil(level.getBlockState(pos))
            || !level.getBlockState(pos.below()).isSolidRender()
            || !SiteClearance.vegetation(level.getBlockState(pos.above()))
            || plots.protectedAt(pos) || plots.villages().roads().near(pos, 0)
            || !TerrainSurface.above(level, pos.getX(), pos.getZ()).below().equals(pos)) return false;
        for (var side : Direction.Plane.HORIZONTAL) {
            var neighbor = pos.relative(side);
            if (!level.isLoaded(neighbor) || !level.getFluidState(neighbor).isEmpty()) return false;
        }
        return true;
    }

    private static void find(Villager worker, ServerLevel level, CompoundTag data, Territory area, BlockPos center) {
        int cursor = data.getIntOr("dirtScan", 0);
        boolean flat = data.getBooleanOr("dirtFlat", false);
        long[] dug = data.getLongArray("dugDirtColumns").orElseGet(() -> new long[0]);
        var pit = data.contains("dirtPit") ? BlockPos.of(data.getLongOr("dirtPit", 0)) : null;
        int routes = 0;
        for (int n = 0; n < 32 && cursor < SIDE * SIDE; n++) {
            var shift = SquareSpiral.offset(Math.max(0, cursor++));
            var column = (pit == null ? center : pit).offset(shift.x(), 0, shift.y());
            if (!area.contains(column) || !level.isLoaded(column)) continue;
            var pos = TerrainSurface.above(level, column.getX(), column.getZ()).below();
            if (Math.abs(pos.getY() - center.getY()) > 6 || !usable(level, data, pos)) continue;
            if (alreadyDug(dug, pos) || !suitableHeight(level, pos, flat, pit, dug)) continue;
            var path = DryRoute.to(worker, level, area, pos, new AABB(pos.above()));
            if (path != null && Plots.of(level).claim(worker.getUUID(), pos, level.getGameTime())) {
                data.putLong("dirtSource", pos.asLong());
                data.putLong("dirtUntil", level.getGameTime() + 600);
                worker.getNavigation().moveTo(path, Territory.speed(1));
                break;
            }
            if (++routes == 3) break;
        }
        if (cursor >= SIDE * SIDE) {
            data.remove("dirtScan");
            if (!data.contains("dirtSource")) {
                if (!flat) {
                    data.putBoolean("dirtFlat", true);
                    return;
                }
                data.remove("dirtFlat");
                data.remove("dirtPit");
                data.putLong("dirtRetry", level.getGameTime() + 200);
                data.putString("blocked", "no reachable dirt");
            }
        } else data.putInt("dirtScan", cursor);
    }

    private static boolean alreadyDug(long[] dug, BlockPos pos) {
        long key = pos.atY(0).asLong();
        return java.util.Arrays.stream(dug).anyMatch(column -> column == key);
    }

    private static boolean suitableHeight(ServerLevel level, BlockPos pos, boolean flat, BlockPos pit, long[] dug) {
        if (pit != null && pit.getY() != pos.getY()) return false;
        int loweredEdges = 0;
        int maxDrop = 0;
        for (var side : Direction.Plane.HORIZONTAL) {
            var adjacent = pos.relative(side);
            int height = TerrainSurface.above(level, adjacent.getX(), adjacent.getZ()).getY() - 1;
            int drop = pos.getY() - height;
            if (drop < 0 || flat && drop != 0 && (pit == null || drop != 1 || !alreadyDug(dug, adjacent))) return false;
            if (drop > 0) loweredEdges++;
            maxDrop = Math.max(maxDrop, drop);
        }
        return flat ? pit == null || loweredEdges > 0 : loweredEdges >= 2 || maxDrop >= 2;
    }
}
