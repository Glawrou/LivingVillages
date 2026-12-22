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
            data.putInt("wake", 5 + rng.nextInt(3));
            data.putBoolean("morningShift", true);
            data.putInt("hours", 6 + rng.nextInt(5));
            int earliest = Math.clamp(Integer.getInteger("livingvillages.bedtime", 21), 19, 22);
            data.putInt("bedtime", earliest + rng.nextInt(3));
            data.putInt("efficiency", 80 + rng.nextInt(21));
            data.putInt("first", rng.nextInt(8));
            data.putInt("last", rng.nextInt(8) + (LivingVillages.archer(worker) ? 8 : 0));
            worker.setCustomName(name(data.getIntOr("first", 0), data.getIntOr("last", 0)));
            worker.setCustomNameVisible(true);
        } else if (!data.getBooleanOr("morningShift", false)) {
            // Сохраняем индивидуальный разброс старого расписания и сдвигаем его один раз.
            data.putInt("wake", Math.clamp(data.getIntOr("wake", 8) - 2, 5, 7));
            data.putBoolean("morningShift", true);
        }
        return new Schedule(data.getIntOr("wake", 6), data.getIntOr("hours", 8),
            data.getIntOr("bedtime", 22), data.getIntOr("efficiency", 90));
    }

    static void shelter(Villager worker, CompoundTag data) {
        var origin = PlotLayout.of(data).origin();
        if (HomeEntry.enter(worker, data, origin, .8)
            || DoorTraffic.clearEntrance(worker, (ServerLevel)worker.level(), data)) {
            Activity.set(data, "going_home");
        } else {
            worker.getNavigation().stop();
            Activity.set(data, "resting");
        }
    }

    static boolean night(ServerLevel level) {
        int tick = Math.floorMod(level.getOverworldClockTime(), 24000);
        return tick >= 12000 && tick < 23000;
    }

    static boolean nightRest(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
        if (!night(level) || data.getIntOr("tier", 0) < 1 || data.contains("moving")
            || data.contains("building") || data.contains("grade")) {
            data.remove("nightRest");
            data.remove("restSpot");
            return false;
        }
        if (!data.contains("nightRest")) {
            data.putBoolean("nightRest", true);
            data.remove("walkTo");
            data.remove("threat");
            data.remove("chasing");
            worker.getNavigation().stop();
            plots.villages().meetings().cancel(worker.getUUID());
        }
        var origin = PlotLayout.of(data).origin();
        if (data.contains("nap")) Resting.wake(worker, data);
        boolean inside = HomeEntry.arrived(worker, level, data) || worker.isSleeping() && !data.contains("floorSleep");
        if (inside && Safety.defendRoom(worker, level, data)) return true;
        boolean sleep = bedtime(worker, level, data);
        boolean eating = Needs.tick(worker, level, data, sleep || !inside, false);
        if (!inside) {
            if (data.contains("floorSleep")) Resting.wake(worker, data);
            Activity.set(data, "going_home");
            if (!HomeEntry.enter(worker, data, origin, 1)) worker.getNavigation().stop();
        } else if (eating) {
            Activity.set(data, "eating");
        } else if (sleep) {
            data.putBoolean("earlySleep", true);
            Resting.sleep(worker, level, data);
        } else {
            Resting.wake(worker, data);
            shelter(worker, data);
        }
        return true;
    }

    static boolean bedtime(Villager worker, ServerLevel level, CompoundTag data) {
        return profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.SLEEP
            || night(level) && (level.isRaining() || level.isThundering() || data.getBooleanOr("earlySleep", false));
    }

    static void wakeForWork(Villager worker, ServerLevel level, CompoundTag data) {
        if (worker.getPose() != Pose.SLEEPING && !worker.isSleeping() && !data.contains("floorSleep")) return;
        if (profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.WORK && !bedtime(worker, level, data))
            Resting.wake(worker, data);
    }

    static boolean workShift(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
        boolean meeting = !bedtime(worker, level, data) && plots.villages().meetings().visit(worker, level, data);
        return !meeting && working(worker, level, data);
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
        var anchor = BlockPos.of(data.getLongOr("plot", data.getLongOr("bench", worker.blockPosition().asLong())));
        var area = Territory.around(anchor);
        if (activity == Schedule.Activity.WORK) {
            data.remove("walkTo");
            return !GroundItems.collect(worker, level, data, area, 3);
        }
        Stroll.advance(worker, level, data, area);
        return false;
    }
}
