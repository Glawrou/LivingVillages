package dev.livingvillages;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Проверяет достижимость соседней клетки без плавания и выхода за границы территории. */
final class DryRoute {
    static boolean beside(Villager worker, BlockPos target) {
        return worker.blockPosition().atY(target.getY()).distManhattan(target) == 1
            && Math.abs(worker.getBlockY() - target.getY()) <= 1 && !worker.isInWater()
            && !worker.getBoundingBox().intersects(new AABB(target))
            && Access.visible(worker, worker.getEyePosition(), target);
    }

    static Path to(Villager worker, ServerLevel level, Territory area, BlockPos target) {
        return to(worker, level, area, target, null);
    }

    static Path to(Villager worker, ServerLevel level, Territory area, BlockPos target, AABB clearance) {
        Set<BlockPos> goals = new HashSet<>();
        for (var side : Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                var pos = target.relative(side).above(dy);
                if (standingSpot(worker, level, area, target, pos, clearance)) goals.add(pos);
            }
        }
        if (goals.isEmpty()) return null;
        var nav = worker.getNavigation();
        nav.setRequiredPathLength(48);
        var path = nav.createPath(goals, 0);
        return safe(level, area, path) ? path : null;
    }

    static boolean approach(Villager worker, ServerLevel level, Territory area, BlockPos target) {
        return approach(worker, level, area, target, null);
    }

    static boolean approach(Villager worker, ServerLevel level, Territory area, BlockPos target, AABB clearance) {
        var nav = worker.getNavigation();
        var feet = worker.blockPosition();
        if (beside(worker, target)) {
            if (clearance == null || !worker.getBoundingBox().intersects(clearance)) {
                nav.stop();
                return true;
            }
            if (standingSpot(worker, level, area, target, feet, clearance)) {
                nav.stop();
                center(worker, feet);
                return false;
            }
        }
        if (!nav.isDone()) {
            if (worker.tickCount % 10 != 0) return false;
            if (safe(level, area, nav.getPath())) {
                var goal = nav.getPath().getTarget();
                if (goal.atY(target.getY()).distManhattan(target) == 1 && clearAtCenter(worker, goal, clearance)) return false;
            }
            nav.stop();
        }
        if (worker.tickCount % 10 != 0) return false;
        var path = to(worker, level, area, target, clearance);
        if (path != null) {
            if (path.getTarget().equals(feet)) center(worker, feet);
            else nav.moveTo(path, Territory.speed(1));
        }
        return false;
    }

    private static boolean standingSpot(Villager worker, ServerLevel level, Territory area, BlockPos target,
            BlockPos pos, AABB clearance) {
        return area.contains(pos) && Access.stand(level, pos) && clearAtCenter(worker, pos, clearance)
            && Access.visible(worker, Vec3.atBottomCenterOf(pos).add(0, worker.getEyeHeight(), 0), target);
    }

    static boolean clearAtCenter(Villager worker, BlockPos pos, AABB clearance) {
        return clearance == null || !worker.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(worker.position()))
            .intersects(clearance);
    }

    static void center(Villager worker, BlockPos feet) {
        worker.getMoveControl().setWantedPosition(feet.getX() + .5, worker.getY(), feet.getZ() + .5, Territory.speed(1));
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
