package dev.livingvillages;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Ищет обход между подвалом и двором без срезания углов на поворотах лестницы. */
record StorageRoute(Villager worker, ServerLevel level, PlotLayout lot, Territory area) {
    private static final int MARGIN = 3;
    private static final int[] HEIGHTS = {0, 1, -1};

    Path find(Set<BlockPos> goals) {
        var start = worker.blockPosition();
        if (!lot.near(start, MARGIN) || goals.stream().noneMatch(p -> lot.near(p, MARGIN))) return null;
        var map = WalkingMap.existing(level);
        var preferred = find(goals, start, map);
        return preferred != null || map == null ? preferred : find(goals, start, null);
    }

    private Path find(Set<BlockPos> goals, BlockPos start, WalkingMap safeEdges) {
        var queue = new ArrayDeque<BlockPos>();
        var previous = new HashMap<BlockPos, BlockPos>();
        previous.put(start, start);
        queue.add(start);
        while (!queue.isEmpty() && previous.size() <= 768) {
            var from = queue.removeFirst();
            if (goals.contains(from)) return path(previous, from);
            for (var direction : Direction.Plane.HORIZONTAL) {
                var column = from.relative(direction);
                if (!lot.near(column, MARGIN) || !area.contains(column) || !level.isLoaded(column)) continue;
                for (int dy : HEIGHTS) {
                    var next = column.above(dy);
                    if (previous.containsKey(next)) break;
                    if (!passable(from, next)) continue;
                    if (safeEdges != null && safeEdges.hazard(level, next)) break;
                    previous.put(next, from);
                    queue.addLast(next);
                    break;
                }
            }
        }
        return null;
    }

    private boolean passable(BlockPos from, BlockPos next) {
        var floor = level.getBlockState(next.below());
        boolean stairs = floor.getBlock() instanceof StairBlock && floor.getValue(StairBlock.HALF) == Half.BOTTOM;
        if (!stairs && !Access.supported(level, next)) return false;
        if (!floor.getFluidState().isEmpty() || Worker.verticalTrapdoor(level, next)
            || ConstructionSite.closed(worker, level, next) || !CreeperAvoidance.allows(worker, from, next)) return false;
        if (from.getY() != next.getY()) {
            var lower = from.getY() < next.getY() ? from : next;
            if (!clear(lower.above(2))) return false;
        }
        var state = level.getBlockState(next);
        if (state.getBlock() instanceof DoorBlock door)
            return door.type().canOpenByHand() && level.getBlockState(next.above()).is(door);
        return clear(next) && clear(next.above())
            && WalkNodeEvaluator.getPathTypeStatic(worker, next) == PathType.WALKABLE;
    }

    private boolean clear(BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    private Path path(HashMap<BlockPos, BlockPos> previous, BlockPos end) {
        var nodes = new ArrayList<Node>();
        for (var pos = end; ; pos = previous.get(pos)) {
            var node = new Node(pos.getX(), pos.getY(), pos.getZ());
            node.type = level.getBlockState(pos).getBlock() instanceof DoorBlock
                ? PathType.WALKABLE_DOOR : PathType.WALKABLE;
            node.costMalus = Worker.walkingCost(level, pos);
            nodes.add(node);
            if (pos.equals(previous.get(pos))) break;
        }
        java.util.Collections.reverse(nodes);
        return new Path(nodes, end, true);
    }
}
