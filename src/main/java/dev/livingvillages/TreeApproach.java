package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/** Ведёт работника к основанию дерева и находит ближайшую помеху в проходе высотой два блока. */
final class TreeApproach {
    private final Territory area;
    private final ServerLevel level;
    private final Villager worker;

    TreeApproach(Territory area, ServerLevel level, Villager worker) {
        this.area = area;
        this.level = level;
        this.worker = worker;
    }

    boolean beside(BlockPos trunk) {
        var feet = worker.blockPosition();
        int dx = Math.abs(feet.getX() - trunk.getX());
        int dz = Math.abs(feet.getZ() - trunk.getZ());
        return dx + dz <= 1 && Math.abs(feet.getY() - trunk.getY()) <= 1;
    }

    BlockPos obstacle(BlockPos target) {
        var feet = worker.blockPosition();
        var goal = target.atY(feet.getY());
        BlockPos best = null;
        double distance = feet.distSqr(goal);
        for (var direction : Direction.Plane.HORIZONTAL) {
            var next = feet.relative(direction);
            double d = next.distSqr(goal);
            if (d >= distance || !area.contains(next) || !level.isLoaded(next)
                || !level.getBlockState(next.below()).isFaceSturdy(level, next.below(), Direction.UP)
                || !level.getFluidState(next).isEmpty() || !level.getFluidState(next.above()).isEmpty()) continue;
            var low = level.getBlockState(next);
            var high = level.getBlockState(next.above());
            boolean bottom = TreeSurvey.naturalLeaf(low);
            boolean top = TreeSurvey.naturalLeaf(high);
            if (!bottom && !top) continue;
            if (!bottom && !low.getCollisionShape(level, next).isEmpty()) continue;
            if (!top && !high.getCollisionShape(level, next.above()).isEmpty()) continue;
            var leaf = top ? next.above() : next;
            if (!Access.visible(worker, worker.getEyePosition(), leaf) || Plots.of(level).protectedAt(leaf)) continue;
            best = leaf;
            distance = d;
        }
        return best;
    }

    void walk(BlockPos trunk, CompoundTag data) {
        var nav = worker.getNavigation();
        long now = level.getGameTime();
        if (data.getLongOr("treeGoal", Long.MIN_VALUE) == trunk.asLong()
            && now < data.getLongOr("treeRouteUntil", 0)) return;
        data.putLong("treeGoal", trunk.asLong());
        data.putLong("treeRouteUntil", now + 10);
        nav.setRequiredPathLength((float)Math.min(80, Math.sqrt(trunk.distToCenterSqr(worker.position())) + 16));
        // Поиск к одиночному твёрдому блоку может перенести цель на вершину кроны.
        var goals = new java.util.HashSet<BlockPos>();
        for (var direction : Direction.Plane.HORIZONTAL) {
            var side = trunk.relative(direction);
            if (!area.contains(side) || !level.isLoaded(side)) continue;
            for (int dy = -1; dy <= 1; dy++) {
                var spot = side.above(dy);
                if (Access.stand(level, spot) && !level.getBlockState(spot.below()).is(net.minecraft.tags.BlockTags.LEAVES))
                    goals.add(spot);
            }
        }
        if (goals.isEmpty()) goals.add(trunk);
        var path = nav.createPath(goals, goals.contains(trunk) ? 1 : 0);
        if (path == null) return;
        // Неполный маршрут приводит к краю кроны, где можно расчистить следующий шаг.
        for (int i = 0; i < path.getNodeCount(); i++) if (!area.contains(path.getNodePos(i))) return;
        nav.moveTo(path, Territory.speed(1));
    }
}
