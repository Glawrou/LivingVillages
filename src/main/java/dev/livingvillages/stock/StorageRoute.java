package dev.livingvillages.stock;

import dev.livingvillages.construction.ConstructionSite;
import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.WalkingMap;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.safety.CreeperAvoidance;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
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

/// Ищет обход между подвалом и двором без срезания углов на поворотах лестницы.
/// @param worker Житель, для которого строится маршрут.
/// @param level Серверное измерение.
/// @param lot Участок со складом.
/// @param area Рабочая зона.
public record StorageRoute(Villager worker, ServerLevel level, PlotLayout lot, Territory area) {
    private static final int MARGIN = 3;
    private static final int SEARCH_LIMIT = 768;
    private static final int[] HEIGHTS = {0, 1, -1};

    /// Ищет доступную клетку назначения у склада.
    /// @param goals Допустимые позиции ног жителя в блоках мира.
    /// @return Маршрут Minecraft или null при отсутствии подходящего пути.
    public Path find(Set<BlockPos> goals) {
        var start = worker.blockPosition();
        if (!lot.near(start, MARGIN) || goals.stream().noneMatch(p -> lot.near(p, MARGIN))) return null;
        var map = WalkingMap.existing(level);
        var preferred = find(goals, start, map);
        return preferred != null || map == null ? preferred : find(goals, start, null);
    }

    private Path find(Set<BlockPos> goals, BlockPos start, WalkingMap safeEdges) {
        var search = BreadthFirstSearch.search(start, (from, visited) -> neighbors(from, visited, safeEdges),
            goals::contains, SEARCH_LIMIT);
        return search.goal().map(end -> path(search.pathTo(end), end)).orElse(null);
    }

    private List<BlockPos> neighbors(BlockPos from, Predicate<BlockPos> visited, WalkingMap safeEdges) {
        var result = new ArrayList<BlockPos>(4);
        for (var direction : Direction.Plane.HORIZONTAL) {
            var column = from.relative(direction);
            if (!lot.near(column, MARGIN) || !area.contains(column) || !level.isLoaded(column)) continue;
            for (int dy : HEIGHTS) {
                var next = column.above(dy);
                if (visited.test(next)) break;
                if (!passable(from, next)) continue;
                if (safeEdges != null && safeEdges.hazard(level, next)) break;
                result.add(next);
                break;
            }
        }
        return result;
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

    private Path path(List<BlockPos> positions, BlockPos end) {
        var nodes = new ArrayList<Node>(positions.size());
        for (var pos : positions) {
            var node = new Node(pos.getX(), pos.getY(), pos.getZ());
            node.type = level.getBlockState(pos).getBlock() instanceof DoorBlock
                ? PathType.WALKABLE_DOOR : PathType.WALKABLE;
            node.costMalus = Worker.walkingCost(level, pos);
            nodes.add(node);
        }
        return new Path(nodes, end, true);
    }
}
