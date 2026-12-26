package dev.livingvillages.forestry;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.RouteProgress;
import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Path;

/// Ведёт работника к основанию дерева и находит ближайшую помеху в проходе высотой два блока.
final class TreeApproach {
    private final Territory area;
    private final ServerLevel level;
    private final Villager worker;

    private final java.util.function.Predicate<BlockPos> accessible;

    TreeApproach(Territory area, ServerLevel level, Villager worker, java.util.function.Predicate<BlockPos> accessible) {
        this.accessible = accessible;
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

    private boolean removable(BlockPos p) {
        return accessible.test(p) && TreeSurvey.naturalLeaf(level.getBlockState(p))
            && level.getFluidState(p).isEmpty();
    }

    private boolean clearable(BlockPos p) {
        var state = level.getBlockState(p);
        return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
            && (state.getCollisionShape(level, p).isEmpty() || removable(p));
    }

    private boolean passage(BlockPos feet) {
        if (!area.contains(feet) || !level.isLoaded(feet)) return false;
        return Access.supported(level, feet) && !level.getBlockState(feet.below()).is(BlockTags.LEAVES)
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

    private BlockPos overhead(BlockPos next) {
        var feet = worker.blockPosition();
        if (next.getY() != feet.getY() + 1 || feet.distManhattan(next.below()) != 1) return null;
        var leaf = feet.above(2);
        return removable(leaf) && Access.visible(worker, worker.getEyePosition(), leaf) ? leaf : null;
    }

    private BlockPos nearby(BlockPos trunk) {
        var feet = worker.blockPosition();
        var goal = trunk.atY(feet.getY());
        BlockPos best = null;
        double distance = feet.distSqr(goal);
        for (var side : Direction.Plane.HORIZONTAL) {
            var next = feet.relative(side);
            if (next.distSqr(goal) >= distance) continue;
            if (overhead(next.above()) != null && (open(next.above()) || passage(next.above())))
                return feet.above();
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
        return area.canReach(path, (i, pos) -> level.isLoaded(pos)
            && (i == 0 || !level.getBlockState(pos.below()).is(BlockTags.LEAVES)));
    }

    static void reset(CompoundTag data) {
        for (String key : new String[]{"treeGoal", "treeRouteUntil", "treeStep", "treeFeet", "treeMoved", "treeRoute", "treeHeight"})
            data.remove(key);
    }

    BlockPos advance(BlockPos log, boolean base, CompoundTag data) {
        var nav = worker.getNavigation();
        long now = level.getGameTime();
        if (data.getLongOr("treeGoal", Long.MIN_VALUE) != log.asLong() || !data.contains("treeRoute")) {
            reset(data);
            nav.stop();
            data.putLong("treeGoal", log.asLong());
            data.putInt("treeHeight", base ? log.getY() : worker.getBlockY());
            data.put("treeRoute", new CompoundTag());
        }
        if (data.contains("treeStep")) {
            var step = BlockPos.of(data.getLongOr("treeStep", 0));
            var leaf = visibleLeaf(step);
            if (leaf != null) return leaf;
        }
        var path = nav.getPath();
        if (path != null && !path.isDone() && path.getNextNodePos().getY() == worker.getBlockY() + 1) {
            var next = path.getNextNodePos();
            var leaf = overhead(next);
            if (leaf != null) return leaf;
            Access.stepUp(worker, level, next);
        }
        if (now < data.getLongOr("treeRouteUntil", 0)) return null;
        var progress = new RouteProgress(data.getCompoundOrEmpty("treeRoute"), now);
        boolean stuck = progress.stalled(worker, path);
        if (!stuck && !nav.isDone() && path.canReach() && path.getTarget().equals(progress.target())) {
            data.putLong("treeRouteUntil", now + 5);
            return null;
        }
        var trunk = log.atY(data.getIntOr("treeHeight", log.getY()));
        nav.stop();
        data.remove("treeStep");
        data.putLong("treeRouteUntil", now + 10);
        return plan(trunk, data, progress, stuck);
    }

    private BlockPos plan(BlockPos trunk, CompoundTag data, RouteProgress progress, boolean stuck) {
        var nav = worker.getNavigation();
        long now = level.getGameTime();
        var open = new java.util.HashSet<BlockPos>();
        var blocked = new java.util.HashSet<BlockPos>();
        for (var side : Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                var spot = trunk.relative(side).above(dy);
                if (open(spot)) open.add(spot);
                else if (passage(spot)) blocked.add(spot);
            }
        }
        var preferred = progress.target();
        var skipped = new java.util.HashSet<BlockPos>();
        if (progress.hasFailures()) {
            for (var pos : open) if (progress.coolingDown(pos)) skipped.add(pos);
            for (var pos : blocked) if (progress.coolingDown(pos)) skipped.add(pos);
            open.removeAll(skipped);
            blocked.removeAll(skipped);
        }
        nav.setRequiredPathLength(80);
        // Сохраняем выбранную сторону при пересчёте, пока она остаётся доступной.
        if (preferred != null && open.remove(preferred)) {
            var direct = nav.createPath(java.util.Set.of(preferred), 0);
            if (usable(direct)) {
                follow(direct, progress);
                return null;
            }
            blocked.add(preferred);
        }
        if (!open.isEmpty()) {
            var ordinary = nav.createPath(open, 0);
            if (usable(ordinary)) {
                follow(ordinary, progress);
                return null;
            }
        }
        open.addAll(blocked);
        // Единственный выход повторяем с прямыми шагами вместо диагонального захода.
        if (open.isEmpty() && stuck) open.addAll(skipped);
        var path = open.isEmpty() ? null : new LeafPassage(level, area, this::passage).find(worker, open);
        if (!usable(path)) {
            var step = nearby(trunk);
            if (step != null) {
                data.putLong("treeStep", step.asLong());
                return visibleLeaf(step);
            }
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
        if (path.getNodeCount() > 0) follow(path, progress);
        return null;
    }

    private void follow(Path path, RouteProgress progress) {
        progress.select(path.getTarget());
        worker.getNavigation().moveTo(path, Territory.speed(1));
    }
}
