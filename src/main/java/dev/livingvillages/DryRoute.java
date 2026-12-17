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
        return worker.blockPosition().distManhattan(target) == 1 && worker.getBlockY() == target.getY()
            && !worker.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(target))
            && Access.visible(worker, worker.getEyePosition(), target);
    }

    static Path to(Villager worker, ServerLevel level, Territory area, BlockPos target) {
        Set<BlockPos> goals = new HashSet<>();
        for (var side : Direction.Plane.HORIZONTAL) {
            var pos = target.relative(side);
            if (area.contains(pos) && Access.stand(level, pos)
                && Access.visible(worker, Vec3.atBottomCenterOf(pos).add(0, worker.getEyeHeight(), 0), target)) goals.add(pos);
        }
        if (goals.isEmpty()) return null;
        var nav = worker.getNavigation();
        nav.setRequiredPathLength(48);
        var path = nav.createPath(goals, 0);
        return safe(level, area, path) ? path : null;
    }

    static boolean safe(ServerLevel level, Territory area, Path path) {
        if (path == null || !path.canReach()) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            var p = path.getNodePos(i);
            if (!area.contains(p) || !level.isLoaded(p) || !level.getFluidState(p).isEmpty()
                || !level.getFluidState(p.below()).isEmpty() || !level.getFluidState(p.above()).isEmpty()) return false;
        }
        return true;
    }
}
