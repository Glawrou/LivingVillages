package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.BedBlock;

final class Routine {
    static Component name(int first, int last) {
        return Component.translatable("livingvillages.name",
            Component.translatable("livingvillages.first." + first),
            Component.translatable("livingvillages.last." + last));
    }

    static Schedule profile(Villager worker, CompoundTag data) {
        if (!data.contains("wake")) {
            var rng = worker.getRandom();
            data.putInt("wake", 7 + rng.nextInt(3));
            data.putInt("hours", 6 + rng.nextInt(5));
            int earliest = Math.clamp(Integer.getInteger("livingvillages.bedtime", 21), 19, 22);
            data.putInt("bedtime", earliest + rng.nextInt(3));
            data.putInt("efficiency", 80 + rng.nextInt(21));
            data.putInt("first", rng.nextInt(8));
            data.putInt("last", rng.nextInt(8));
            worker.setCustomName(name(data.getIntOr("first", 0), data.getIntOr("last", 0)));
            worker.setCustomNameVisible(true);
        }
        return new Schedule(data.getIntOr("wake", 8), data.getIntOr("hours", 8),
            data.getIntOr("bedtime", 22), data.getIntOr("efficiency", 90));
    }

    static void shelter(Villager worker, CompoundTag data) {
        var origin = PlotLayout.of(data).origin();
        if (HomeEntry.enter(worker, data, origin, .8)) {
            Activity.set(data, "going_home");
        } else {
            worker.getNavigation().stop();
            Activity.set(data, "resting");
        }
    }

    static boolean night(ServerLevel level) {
        return Math.floorMod(level.getOverworldClockTime(), 24000) >= 13000;
    }

    static boolean bedtime(Villager worker, ServerLevel level, CompoundTag data) {
        return profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.SLEEP
            || night(level) && (level.isRaining() || level.isThundering() || data.getBooleanOr("earlySleep", false));
    }

    static boolean working(Villager worker, ServerLevel level, CompoundTag data) {
        var activity = profile(worker, data).at(level.getOverworldClockTime());
        if (!night(level)) data.remove("earlySleep");
        if (bedtime(worker, level, data)) {
            if (night(level)) data.putBoolean("earlySleep", true);
            Activity.set(data, "sleeping");
            Resting.sleep(worker, level, data);
            return false;
        }
        if (activity == Schedule.Activity.LEISURE && data.getIntOr("tier", 0) > 0
            && (night(level) || level.isRaining())) {
            Resting.wake(worker, data);
            shelter(worker, data);
            return false;
        }
        if (activity == Schedule.Activity.LEISURE && Resting.nap(worker, level, data)) return false;
        Resting.wake(worker, data);
        if (activity == Schedule.Activity.WORK) return true;
        Activity.set(data, worker.getNavigation().isDone() ? "resting" : "walking");
        if (worker.tickCount % 120 == 0 && worker.getRandom().nextBoolean()) {
            var random = worker.getRandom();
            BlockPos pos = worker.blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            var anchor = BlockPos.of(data.getLongOr("plot", data.getLongOr("bench", worker.blockPosition().asLong())));
            if (level.hasChunkAt(pos)) Territory.around(anchor).approach(worker, pos, .8);
        }
        return false;
    }

}
