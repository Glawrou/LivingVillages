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

    static boolean working(Villager worker, ServerLevel level, CompoundTag data) {
        var activity = profile(worker, data).at(level.getOverworldClockTime());
        if (activity == Schedule.Activity.SLEEP) {
            Activity.set(data, "sleeping");
            sleep(worker, level, data);
            return false;
        }
        if (worker.isSleeping()) worker.stopSleeping();
        if (worker.getPose() == Pose.SLEEPING) worker.setPose(Pose.STANDING);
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

    private static void sleep(Villager worker, ServerLevel level, CompoundTag data) {
        if (worker.isSleeping()) return;
        if (worker.tickCount % 100 == 0 && worker.getBrain().getMemory(MemoryModuleType.HOME).isEmpty()) {
            var anchor = BlockPos.of(data.getLongOr("plot", worker.blockPosition().asLong()));
            var area = Territory.around(anchor);
            level.getPoiManager().take(type -> type.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME),
                (type, pos) -> area.contains(pos) && level.isLoaded(pos)
                    && level.getBlockState(pos).getBlock() instanceof BedBlock
                    && !level.getBlockState(pos).getValue(BedBlock.OCCUPIED), anchor, 12)
                .ifPresent(pos -> worker.getBrain().setMemory(MemoryModuleType.HOME,
                    net.minecraft.core.GlobalPos.of(level.dimension(), pos)));
        }
        var home = worker.getBrain().getMemory(MemoryModuleType.HOME)
            .filter(site -> site.dimension().equals(level.dimension()));
        if (home.isPresent() && level.hasChunkAt(home.get().pos())) {
            var bed = home.get().pos();
            var state = level.getBlockState(bed);
            if (!(state.getBlock() instanceof BedBlock)) {
                worker.getBrain().eraseMemory(MemoryModuleType.HOME);
            } else if (!state.getValue(BedBlock.OCCUPIED)) {
                worker.setPose(Pose.STANDING);
                if (bed.closerToCenterThan(worker.position(), 1.6)) {
                    worker.getNavigation().stop();
                    if (worker.startSleeping(bed)) return;
                } else {
                    var anchor = BlockPos.of(data.getLongOr("plot", worker.blockPosition().asLong()));
                    if (worker.tickCount % 40 == 0) Territory.around(anchor).approach(worker, bed, .8);
                    if (!worker.getNavigation().isDone()) return;
                }
            }
        }
        worker.getNavigation().stop();
        if (worker.onGround()) worker.setPose(Pose.SLEEPING);
    }
}
