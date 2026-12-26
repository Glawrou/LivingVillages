package dev.livingvillages.resident.routine;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/// Чередует переходы между секторами территории с остановками и осмотром окрестностей.
final class Stroll {
    static void advance(Villager worker, ServerLevel level, CompoundTag data, Territory area) {
        long now = level.getGameTime();
        var nav = worker.getNavigation();
        var random = worker.getRandom();
        if (data.contains("walkTo")) {
            var goal = BlockPos.of(data.getLongOr("walkTo", 0));
            if (now >= data.getLongOr("walkUntil", 0) || goal.closerToCenterThan(worker.position(), 1.4)) {
                nav.stop();
                data.remove("walkTo");
                data.putLong("pauseUntil", now + 40 + random.nextInt(81));
            } else {
                Activity.set(data, "walking");
                if (GroundItems.collect(worker, level, data, area, 9)) return;
                if (!nav.isDone() && goal.equals(nav.getTargetPos())) return;
                if (walk(worker, area, goal)) return;
                data.remove("walkTo");
                data.putLong("pauseUntil", now + 25);
            }
        }
        Activity.set(data, "resting");
        if (GroundItems.collect(worker, level, data, area, 3)) return;
        if (now < data.getLongOr("pauseUntil", 0)) {
            if (worker.tickCount % 30 == 0) worker.getLookControl().setLookAt(worker.getX() + random.nextInt(13) - 6,
                worker.getEyeY(), worker.getZ() + random.nextInt(13) - 6, 25, 15);
            return;
        }
        int sector = data.getIntOr("sector", random.nextInt(8));
        nav.setRequiredPathLength(80);
        for (int attempt = 0; attempt < 4; attempt++) {
            sector = (sector + 1 + random.nextInt(2)) % 8;
            double angle = sector * Math.PI / 4 + (random.nextDouble() - .5) * .5;
            int radius = 10 + random.nextInt(12);
            int x = area.x() + 24 + (int)(radius * Math.cos(angle));
            int z = area.z() + 24 + (int)(radius * Math.sin(angle));
            if (!level.hasChunkAt(x, z)) continue;
            var goal = TerrainSurface.above(level, x, z);
            if (goal.closerToCenterThan(worker.position(), 6) || !Access.stand(level, goal)
                || Plots.of(level).protectedAt(goal) || !walk(worker, area, goal)) continue;
            data.putInt("sector", sector);
            data.putLong("walkTo", goal.asLong());
            data.putLong("walkUntil", now + 540);
            Activity.set(data, "walking");
            return;
        }
        data.putLong("pauseUntil", now + 40);
    }

    private static boolean walk(Villager worker, Territory area, BlockPos goal) {
        var nav = worker.getNavigation();
        var path = nav.createPath(goal, 0);
        return area.canReach(path) && nav.moveTo(path, Territory.speed(.8));
    }
}
