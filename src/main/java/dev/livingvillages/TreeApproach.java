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

    private boolean open(BlockPos feet) {
        return area.contains(feet) && Access.stand(level, feet)
            && !level.getBlockState(feet.below()).is(net.minecraft.tags.BlockTags.LEAVES);
    }

    private BlockPos visibleLeaf(LeafPassage passage, BlockPos step) {
        for (var pos : new BlockPos[]{step.above(), step}) {
            if (passage.removable(pos) && Access.visible(worker, worker.getEyePosition(), pos)) return pos;
        }
        return null;
    }

    private boolean usable(net.minecraft.world.level.pathfinder.Path path) {
        if (path == null || !path.canReach()) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            var pos = path.getNodePos(i);
            if (!area.contains(pos) || !level.isLoaded(pos)
                || level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.LEAVES)) return false;
        }
        return true;
    }

    static void reset(CompoundTag data) {
        for (String key : new String[]{"treeGoal", "treeRouteUntil", "treeStep", "treeFeet", "treeMoved"})
            data.remove(key);
    }

    BlockPos advance(BlockPos trunk, CompoundTag data) {
        var nav = worker.getNavigation();
        long now = level.getGameTime();
        var feet = worker.blockPosition();
        if (data.getLongOr("treeGoal", Long.MIN_VALUE) != trunk.asLong()) {
            reset(data);
            nav.stop();
            data.putLong("treeGoal", trunk.asLong());
        }
        var passage = new LeafPassage(level, area);
        if (data.contains("treeStep")) {
            var step = BlockPos.of(data.getLongOr("treeStep", 0));
            var leaf = visibleLeaf(passage, step);
            if (leaf != null) return leaf;
        }
        if (data.getLongOr("treeFeet", Long.MIN_VALUE) != feet.asLong()) {
            data.putLong("treeFeet", feet.asLong());
            data.putLong("treeMoved", now);
        }
        if (now < data.getLongOr("treeRouteUntil", 0)) return null;
        boolean stuck = now - data.getLongOr("treeMoved", now) >= 40;
        if (!nav.isDone() && !stuck && nav.getPath().canReach()) return null;
        nav.stop();
        data.remove("treeStep");
        data.putLong("treeRouteUntil", now + 10);
        var open = new java.util.HashSet<BlockPos>();
        var blocked = new java.util.HashSet<BlockPos>();
        for (var side : Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                var spot = trunk.relative(side).above(dy);
                if (open(spot)) open.add(spot);
                else if (passage.passage(spot)) blocked.add(spot);
            }
        }
        nav.setRequiredPathLength(80);
        var ordinary = open.isEmpty() ? null : nav.createPath(open, 0);
        if (!stuck && usable(ordinary)) {
            nav.moveTo(ordinary, Territory.speed(1));
            return null;
        }
        open.addAll(blocked);
        if (open.isEmpty()) return null;
        var path = passage.find(worker, open);
        if (!usable(path)) {
            if (usable(ordinary)) nav.moveTo(ordinary, Territory.speed(1));
            data.putLong("treeRouteUntil", now + 40);
            return null;
        }
        // В навигацию передаём только свободную часть пути до первой преграды.
        for (int i = 0; i < path.getNodeCount(); i++) {
            var step = path.getNodePos(i);
            if (!passage.passage(step)) continue;
            data.putLong("treeStep", step.asLong());
            var leaf = visibleLeaf(passage, step);
            if (leaf != null) return leaf;
            path.truncateNodes(i);
            break;
        }
        if (path.getNodeCount() > 0) nav.moveTo(path, Territory.speed(1));
        return null;
    }
}
