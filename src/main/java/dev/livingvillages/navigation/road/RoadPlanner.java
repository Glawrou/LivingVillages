package dev.livingvillages.navigation.road;

import dev.livingvillages.math.geometry.bounds.Bounds2Int;
import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.math.graph.SearchTree;
import dev.livingvillages.math.vector.Vector2Int;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/// Планирует дорожные коридоры из смежных секторов 3 × 3.
public final class RoadPlanner
{
    private static final int SIZE = PlotLayout.CELL;
    private static final int REACH = 5 * 16;

    private RoadPlanner() {}

    /// Ищет кратчайший коридор от выхода дома до существующей сети.
    /// @param level Мир, в котором проверяется проход.
    /// @param plots Реестр занятых участков мира.
    /// @param house Дом, клетки которого исключаются из коридора.
    /// @param from Положение ног у выхода в блоках мира.
    /// @param roads Координаты секторов существующей сети.
    /// @param allowed Проверка доступности столбца нового сектора.
    /// @return Начала секторов с высотами их центров или пустой список при отсутствии пути.
    public static List<BlockPos> connect(ServerLevel level, Plots plots, TradePlots.Home house, BlockPos from,
            List<BlockPos> roads, Predicate<BlockPos> allowed)
    {
        if (roads.isEmpty()) return List.of();
        var terrain = new RoadTerrain(level, plots, house);
        var first = terrain.sector(PlotLayout.sectorCorner(from).atY(0)).orElse(null);
        if (first == null || !first.reaches(from)) return List.of();

        var targets = new HashSet<>(roads);
        var columns = new HashSet<BlockPos>();
        for (var road : roads) columns.add(road.atY(0));
        var search = flood(terrain, first, sector -> targets.contains(sector.display()),
                pos -> columns.contains(pos) || allowed.test(pos));
        return search.goal().map(end -> path(search, end)).orElseGet(List::of);
    }

    static List<BlockPos> network(ServerLevel level, Plots plots, BlockPos entrance, BlockPos center,
            Predicate<BlockPos> allowed)
    {
        var start = PlotLayout.sectorCorner(entrance).atY(0);
        var terrain = new RoadTerrain(level, plots, null);
        var first = terrain.sector(start).orElse(null);
        if (first == null || !first.reaches(entrance)) return List.of();

        var search = flood(terrain, first, sector -> false, allowed);
        var towardCenter = center.atY(0);
        var towardEdge = start.offset(start.getX() - center.getX(), 0, start.getZ() - center.getZ());
        var main = new LinkedHashSet<>(path(search, nearest(search, towardCenter)));
        main.addAll(path(search, nearest(search, towardEdge)));
        int dx = Math.abs(towardEdge.getX() - start.getX());
        int dz = Math.abs(towardEdge.getZ() - start.getZ());
        var sides = dx >= dz ? List.of(Direction.NORTH, Direction.SOUTH) : List.of(Direction.EAST, Direction.WEST);
        for (var side : sides)
        {
            var variation = new Random(level.getSeed() ^ start.asLong() ^ side.ordinal());
            int length = REACH / 3 + variation.nextInt(REACH / 3);
            int shift = (variation.nextInt(5) - 2) * SIZE;
            var end = nearest(search, start.relative(side, length).relative(side.getClockWise(), shift));
            var branch = path(search, end);
            if (branch.stream().filter(pos -> !main.contains(pos)).count() >= 3) main.addAll(branch);
        }
        return List.copyOf(main);
    }

    private static RoadSector nearest(SearchTree<RoadSector> search, BlockPos target)
    {
        return search.nodes().stream().min(Comparator.<RoadSector>comparingDouble(node -> target.distSqr(node.corner()))
                .thenComparingLong(node -> node.corner().asLong())).orElseThrow();
    }

    private static SearchTree<RoadSector> flood(RoadTerrain terrain, RoadSector first,
            Predicate<RoadSector> finish, Predicate<BlockPos> allowed)
    {
        var start = first.corner();
        var chunkCorner = new Vector2Int(start.getX() & ~15, start.getZ() & ~15);
        var reach = new Vector2Int(REACH, REACH);
        var bounds = new Bounds2Int(chunkCorner.subtract(reach), chunkCorner.add(reach).add(new Vector2Int(16, 16)));
        return BreadthFirstSearch.search(first, sector -> neighbors(terrain, sector, bounds, allowed), finish);
    }

    private static List<RoadSector> neighbors(RoadTerrain terrain, RoadSector sector, Bounds2Int bounds,
            Predicate<BlockPos> allowed)
    {
        var neighbors = new ArrayList<RoadSector>(4);
        for (var direction : Direction.Plane.HORIZONTAL)
        {
            var column = sector.corner().relative(direction, SIZE);
            if (!bounds.contains(new Vector2Int(column.getX(), column.getZ())) || !allowed.test(column)) continue;
            var next = terrain.sector(column).orElse(null);
            if (next != null && sector.connects(next, direction)) neighbors.add(next);
        }
        return neighbors;
    }

    private static List<BlockPos> path(SearchTree<RoadSector> search, RoadSector end)
    {
        return search.pathTo(end).stream().map(RoadSector::display).toList();
    }
}
