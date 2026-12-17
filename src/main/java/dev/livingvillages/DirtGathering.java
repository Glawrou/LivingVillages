package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Ищет открытый грунт по спирали от центра участка, не загружая чанки и не затрагивая участки. */
final class DirtGathering {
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

    static void finish(CompoundTag data) {
        reset(data);
        data.remove("dirtBatch");
        data.remove("dirtScan");
        data.remove("dirtRetry");
    }

    static void advance(Villager worker, ServerLevel level, CompoundTag data, Territory area, long ticks) {
        long now = level.getGameTime();
        if (now < data.getLongOr("dirtRetry", 0)) {
            Activity.set(data, "waiting_dirt");
            return;
        }
        data.remove("blocked");
        Activity.set(data, "finding_dirt");
        if (!data.contains("dirtSource")) {
            find(worker, level, data, area);
            return;
        }
        var pos = BlockPos.of(data.getLongOr("dirtSource", 0));
        if (!usable(level, data, pos) || now > data.getLongOr("dirtUntil", 0)
            || !Plots.of(level).claim(worker.getUUID(), pos, now)) {
            reset(data);
            return;
        }
        if (!DryRoute.approach(worker, level, area, pos)) return;
        WorkAction.look(worker, data, pos);
        long elapsed = data.getLongOr("digDirt", 0) + ticks;
        data.putLong("digDirt", elapsed);
        if (elapsed < 2000) return;
        var state = level.getBlockState(pos);
        var stock = new Stock(worker.getInventory());
        if (!stock.add(Block.getDrops(state, level, pos, null))) {
            data.putString("blocked", "full");
            return;
        }
        if (stock.commit(() -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()))) {
            WorkAction.broken(worker, data, pos, state);
            data.remove("blocked");
        }
        reset(data);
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
        if (!level.isLoaded(pos) || !Groundwork.soil(level.getBlockState(pos))
            || !level.getBlockState(pos.below()).isSolidRender()
            || !SiteClearance.vegetation(level.getBlockState(pos.above()))
            || Plots.of(level).protectedAt(pos)) return false;
        for (var side : Direction.Plane.HORIZONTAL) {
            var neighbor = pos.relative(side);
            if (!level.isLoaded(neighbor) || !level.getFluidState(neighbor).isEmpty()) return false;
        }
        return true;
    }

    private static void find(Villager worker, ServerLevel level, CompoundTag data, Territory area) {
        int cursor = data.getIntOr("dirtScan", 0);
        var center = PlotLayout.of(data).at(4, 0, 4);
        for (int n = 0; n < 32 && cursor < SIDE * SIDE; n++) {
            var column = Territory.spiral(center, cursor++);
            if (!area.contains(column) || !level.isLoaded(column)) continue;
            var pos = Territory.surface(level, column.getX(), column.getZ()).below();
            if (Math.abs(pos.getY() - center.getY()) > 6 || !usable(level, data, pos)) continue;
            var path = DryRoute.to(worker, level, area, pos);
            if (path != null && Plots.of(level).claim(worker.getUUID(), pos, level.getGameTime())) {
                data.putLong("dirtSource", pos.asLong());
                data.putLong("dirtUntil", level.getGameTime() + 600);
                worker.getNavigation().moveTo(path, Territory.speed(1));
            }
            break;
        }
        if (cursor >= SIDE * SIDE) {
            data.remove("dirtScan");
            if (!data.contains("dirtSource")) {
                data.putLong("dirtRetry", level.getGameTime() + 200);
                data.putString("blocked", "no reachable dirt");
            }
        } else data.putInt("dirtScan", cursor);
    }
}
