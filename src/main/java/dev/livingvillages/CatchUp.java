package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.SaplingBlock;
import java.util.WeakHashMap;

final class CatchUp {
    private static final WeakHashMap<ServerLevel, Budget> BUDGETS = new WeakHashMap<>();
    private static final class Budget {
        private long tick;
        private int remaining;

        boolean acquire(long now) {
            if (tick != now) {
                tick = now;
                remaining = Math.clamp(Integer.getInteger("livingvillages.operations", 32), 1, 256);
            }
            return remaining-- > 0;
        }
    }

    static long workingTicks(Schedule schedule, long from, long duration) {
        return before(schedule, from + duration) - before(schedule, from);
    }

    private static long before(Schedule schedule, long time) {
        long daily = schedule.hours() * 1000L;
        long start = (schedule.wake() - 6) * 1000L;
        return Math.floorDiv(time, 24000) * daily + Math.clamp(Math.floorMod(time, 24000) - start, 0L, daily);
    }

    static void snapshot(CompoundTag data, long now, long clock, Schedule schedule) {
        long elapsed = now - data.getLongOr("lastTick", now);
        if (elapsed > 20 && data.contains("plot")) {
            long duration = Math.min(elapsed - 1, 24000L * 365);
            long work = data.contains("building") || data.contains("moving") ? duration
                : workingTicks(schedule, data.getLongOr("clock", clock) + 1, duration);
            data.putLong("pending", Math.min(24000L * 365, data.getLongOr("pending", 0) + work));
            if (duration >= 1000 && data.contains("sapling")) data.putInt("growth", (int)Math.min(12, duration / 1000));
        }
        data.putLong("lastTick", now);
        data.putLong("clock", clock);
    }

    static boolean run(Villager worker, ServerLevel level, CompoundTag data) {
        long pending = data.getLongOr("pending", 0);
        if (pending <= 0 || !data.contains("plot")) return false;
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        var area = Territory.around(plot);
        if (!level.hasChunksAt(new BlockPos(area.x(), plot.getY(), area.z()),
            new BlockPos(area.x() + 47, plot.getY(), area.z() + 47))) return false;
        var budget = BUDGETS.computeIfAbsent(level, ignored -> new Budget());
        if (!budget.acquire(level.getGameTime())) return false;
        data.putBoolean("replay", true);
        try {
            grow(level, data, area);
            long slice = Math.min(pending, 20);
            Worker.economy(worker, level, data, slice * Needs.speed(data));
            data.putLong("pending", pending - slice);
        } finally {
            data.remove("replay");
        }
        return true;
    }

    private static void grow(ServerLevel level, CompoundTag data, Territory area) {
        int attempts = data.getIntOr("growth", 0);
        if (attempts == 0 || !data.contains("sapling")) return;
        data.putInt("growth", attempts - 1);
        var pos = BlockPos.of(data.getLongOr("sapling", 0));
        if (!area.contains(pos) || !level.hasChunksAt(pos.offset(-16, 0, -16), pos.offset(16, 0, 16))
            || Plots.of(level).protectedAt(pos)) return;
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof SaplingBlock && state.is(new Wood(data.getStringOr("wood", "oak")).seed())) {
            state.randomTick(level, pos, level.getRandom());
        } else data.remove("sapling");
    }
}
