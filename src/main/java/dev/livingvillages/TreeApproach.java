package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.pathfinder.Path;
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
            && !level.getBlockState(feet.below()).is(BlockTags.LEAVES);
    }

    boolean removable(BlockPos p) {
        return area.contains(p) && level.isLoaded(p) && TreeSurvey.naturalLeaf(level.getBlockState(p))
            && level.getFluidState(p).isEmpty() && !Plots.of(level).protectedAt(p);
    }

    private boolean clearable(BlockPos p) {
        var state = level.getBlockState(p);
        return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
            && (state.getCollisionShape(level, p).isEmpty() || removable(p));
    }

    boolean passage(BlockPos feet) {
        if (!area.contains(feet) || !level.isLoaded(feet)) return false;
        var floor = feet.below();
        var ground = level.getBlockState(floor);
        return !ground.is(BlockTags.LEAVES) && !WalkingMap.furniture(ground)
            && ground.isFaceSturdy(level, floor, Direction.UP)
            && (removable(feet) || removable(feet.above())) && clearable(feet) && clearable(feet.above());
    }

    private BlockPos visibleLeaf(BlockPos step) {
        if (step.distToCenterSqr(worker.position()) > 18) return null;
        var eyes = worker.getEyePosition();
        if (removable(step.above()) && Access.visible(worker, eyes, step.above())) return step.above();
        return removable(step) && Access.visible(worker, eyes, step) ? step : null;
    }

    private BlockPos obstruction(Path path, int index) {
        var step = path.getNodePos(index);
        if (index > 0) {
            var from = path.getNodePos(index - 1);
            // На ступени нужна высота для прыжка над нижней из двух клеток.
            if (step.getY() != from.getY()) {
                var lower = step.getY() < from.getY() ? step : from;
                if (removable(lower.above(2))) return lower.above();
            }
        }
        return passage(step) ? step : null;
    }

    private BlockPos nearby(BlockPos trunk) {
        var feet = worker.blockPosition();
        var goal = trunk.atY(feet.getY());
        BlockPos best = null;
        double distance = feet.distSqr(goal);
        for (var side : Direction.Plane.HORIZONTAL) {
            var next = feet.relative(side);
            if (next.distSqr(goal) >= distance) continue;
            for (int dy = -1; dy <= 1; dy++) {
                var step = next.above(dy);
                if (!passage(step)) continue;
                var leaf = visibleLeaf(step);
                if (leaf == null) continue;
                best = step;
                distance = next.distSqr(goal);
                break;
            }
        }
        return best;
    }

    private boolean usable(Path path) {
        if (path == null || !path.canReach()) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            var pos = path.getNodePos(i);
            if (!area.contains(pos) || !level.isLoaded(pos)
                || i > 0 && level.getBlockState(pos.below()).is(BlockTags.LEAVES)) return false;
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
        if (data.contains("treeStep")) {
            var step = BlockPos.of(data.getLongOr("treeStep", 0));
            var leaf = visibleLeaf(step);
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
                else if (passage(spot)) blocked.add(spot);
            }
        }
        nav.setRequiredPathLength(80);
        var ordinary = open.isEmpty() ? null : nav.createPath(open, 0);
        if (!stuck && usable(ordinary)) {
            nav.moveTo(ordinary, Territory.speed(1));
            return null;
        }
        open.addAll(blocked);
        var path = open.isEmpty() ? null : new LeafPassage(level, area, this).find(worker, open);
        if (!usable(path)) {
            var step = nearby(trunk);
            if (step != null) {
                data.putLong("treeStep", step.asLong());
                return visibleLeaf(step);
            }
            if (usable(ordinary)) nav.moveTo(ordinary, Territory.speed(1));
            data.putLong("treeRouteUntil", now + 40);
            return null;
        }
        // В навигацию передаём только свободную часть пути до первой преграды.
        for (int i = 0; i < path.getNodeCount(); i++) {
            var step = obstruction(path, i);
            if (step == null) continue;
            data.putLong("treeStep", step.asLong());
            var leaf = visibleLeaf(step);
            if (leaf != null) return leaf;
            path.truncateNodes(i);
            break;
        }
        if (path.getNodeCount() > 0) {
            data.putLong("treeMoved", now);
            nav.moveTo(path, Territory.speed(1));
        }
        return null;
    }
}
