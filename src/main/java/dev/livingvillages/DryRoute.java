package dev.livingvillages;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Проверяет достижимость соседней клетки без плавания и выхода за границы территории. */
final class DryRoute {
    static boolean beside(Villager worker, BlockPos target) {
        return worker.blockPosition().atY(target.getY()).distManhattan(target) == 1
            && Math.abs(worker.getBlockY() - target.getY()) <= 1 && !worker.isInWater()
            && !worker.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(target))
            && Access.visible(worker, worker.getEyePosition(), target);
    }

    static Path to(Villager worker, ServerLevel level, Territory area, BlockPos target) {
        Set<BlockPos> goals = new HashSet<>();
        for (var side : Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                var pos = target.relative(side).above(dy);
                if (area.contains(pos) && Access.stand(level, pos)
                    && Access.visible(worker, Vec3.atBottomCenterOf(pos).add(0, worker.getEyeHeight(), 0), target)) goals.add(pos);
            }
        }
        if (goals.isEmpty()) return null;
        var nav = worker.getNavigation();
        nav.setRequiredPathLength(48);
        var path = nav.createPath(goals, 0);
        return safe(level, area, path) ? path : null;
    }

    static boolean approach(Villager worker, ServerLevel level, Territory area, BlockPos target) {
        var nav = worker.getNavigation();
        if (beside(worker, target)) {
            nav.stop();
            return true;
        }
        if (!nav.isDone()) {
            if (worker.tickCount % 10 != 0) return false;
            if (safe(level, area, nav.getPath()) && nav.getPath().getTarget().atY(target.getY()).distManhattan(target) == 1) return false;
            nav.stop();
        }
        if (worker.tickCount % 10 != 0) return false;
        var path = to(worker, level, area, target);
        if (path != null) {
            if (path.getTarget().equals(worker.blockPosition())) {
                worker.getMoveControl().setWantedPosition(worker.getBlockX() + .5, worker.getY(),
                    worker.getBlockZ() + .5, Territory.speed(1));
            } else nav.moveTo(path, Territory.speed(1));
        }
        return false;
    }

    static boolean safe(ServerLevel level, Territory area, Path path) {
        return area.canReach(path, (i, pos) -> dry(level, pos));
    }

    static boolean loaded(ServerLevel level, Path path) {
        if (path == null) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            if (!level.isLoaded(path.getNodePos(i))) return false;
        }
        return true;
    }

    static boolean safe(ServerLevel level, Path path) {
        if (path == null || !path.canReach()) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            if (!dry(level, path.getNodePos(i))) return false;
        }
        return true;
    }

    private static boolean dry(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getFluidState(pos).isEmpty()
            && level.getFluidState(pos.below()).isEmpty() && level.getFluidState(pos.above()).isEmpty();
    }
}
