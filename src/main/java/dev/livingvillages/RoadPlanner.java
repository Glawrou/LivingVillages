package dev.livingvillages;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

/** Ищет проходимый дорожный коридор из секторов 3 × 3 с поворотами на 90 градусов. */
final class RoadPlanner {
    private static final int SIZE = PlotLayout.CELL;
    private static final int LAST = SIZE - 1;
    private static final int REACH = 5 * 16;

    private record Sector(BlockPos corner, int[] heights) {
        int height(int x, int z) { return heights[z * SIZE + x]; }

        int height(BlockPos pos) { return height(pos.getX() - corner.getX(), pos.getZ() - corner.getZ()); }

        BlockPos display() { return corner.atY(height(SIZE / 2, SIZE / 2)); }

        boolean connects(Sector next, Direction direction) {
            for (int i = 0; i < SIZE; i++) {
                if (Math.abs(edge(direction, i) - next.edge(direction.getOpposite(), i)) > 1) return false;
            }
            return true;
        }

        private int edge(Direction direction, int i) {
            return switch (direction) {
                case NORTH -> height(i, 0);
                case SOUTH -> height(i, LAST);
                case WEST -> height(0, i);
                case EAST -> height(LAST, i);
                default -> throw new IllegalArgumentException("Expected a horizontal direction");
            };
        }
    }

    static List<BlockPos> connect(ServerLevel level, Plots plots, TradePlots.Home house, BlockPos from,
            List<BlockPos> roads, Predicate<BlockPos> allowed) {
        if (roads.isEmpty()) return List.of();
        var start = PlotLayout.sectorCorner(from).atY(0);
        var first = surface(level, plots, house, start);
        if (first == null || Math.abs(first.height(from) - from.getY()) > 1) return List.of();
        var targets = new java.util.HashSet<>(roads);
        var columns = new java.util.HashSet<BlockPos>();
        for (var road : roads) columns.add(road.atY(0));
        var search = flood(level, plots, house, first, sector -> targets.contains(sector.display()),
            pos -> columns.contains(pos) || allowed.test(pos));
        return search.end() == null ? List.of() : path(search.parents(), search.surfaces(), search.end());
    }

    static List<BlockPos> network(ServerLevel level, Plots plots, BlockPos entrance, BlockPos center,
            Predicate<BlockPos> allowed) {
        var start = PlotLayout.sectorCorner(entrance).atY(0);
        var first = surface(level, plots, null, start);
        if (first == null || Math.abs(first.height(entrance) - entrance.getY()) > 1) return List.of();
        var search = flood(level, plots, null, first, sector -> false, allowed);
        var towardCenter = center.atY(0);
        var towardEdge = start.offset(start.getX() - center.getX(), 0, start.getZ() - center.getZ());
        var main = new LinkedHashSet<>(path(search.parents(), search.surfaces(), nearest(search, towardCenter)));
        main.addAll(path(search.parents(), search.surfaces(), nearest(search, towardEdge)));
        int dx = Math.abs(towardEdge.getX() - start.getX()), dz = Math.abs(towardEdge.getZ() - start.getZ());
        var sides = dx >= dz ? List.of(Direction.NORTH, Direction.SOUTH) : List.of(Direction.EAST, Direction.WEST);
        for (var side : sides) {
            var variation = new java.util.Random(level.getSeed() ^ start.asLong() ^ side.ordinal());
            int length = REACH / 3 + variation.nextInt(REACH / 3);
            int shift = (variation.nextInt(5) - 2) * SIZE;
            var end = nearest(search, start.relative(side, length).relative(side.getClockWise(), shift));
            var branch = path(search.parents(), search.surfaces(), end);
            if (branch.stream().filter(pos -> !main.contains(pos)).count() >= 3) main.addAll(branch);
        }
        return List.copyOf(main);
    }

    private static BlockPos nearest(Search search, BlockPos target) {
        return search.parents().keySet().stream().min(java.util.Comparator.<BlockPos>comparingDouble(target::distSqr)
            .thenComparingLong(BlockPos::asLong)).orElseThrow();
    }

    private record Search(HashMap<BlockPos, BlockPos> parents, HashMap<BlockPos, Optional<Sector>> surfaces, BlockPos end) {}

    private static Search flood(ServerLevel level, Plots plots, TradePlots.Home house, Sector first,
            Predicate<Sector> finish, Predicate<BlockPos> allowed) {
        var start = first.corner();
        int minX = (start.getX() & ~15) - REACH, maxX = (start.getX() & ~15) + REACH + 15;
        int minZ = (start.getZ() & ~15) - REACH, maxZ = (start.getZ() & ~15) + REACH + 15;
        var queue = new ArrayDeque<BlockPos>();
        var fromCell = new HashMap<BlockPos, BlockPos>();
        var checkedSurface = new HashMap<BlockPos, Optional<Sector>>();
        checkedSurface.put(start, Optional.of(first));
        queue.add(start);
        fromCell.put(start, null);
        while (!queue.isEmpty()) {
            var pos = queue.removeFirst();
            var sector = checkedSurface.get(pos).orElseThrow();
            if (finish.test(sector)) return new Search(fromCell, checkedSurface, pos);
            for (var direction : Direction.Plane.HORIZONTAL) {
                var column = pos.relative(direction, SIZE);
                if (column.getX() < minX || column.getX() > maxX || column.getZ() < minZ || column.getZ() > maxZ
                    || fromCell.containsKey(column) || !allowed.test(column))
                    continue;
                var next = checkedSurface.computeIfAbsent(column, key -> Optional.ofNullable(surface(level, plots, house, key)))
                    .orElse(null);
                if (next == null || !sector.connects(next, direction)) continue;
                fromCell.put(column, pos);
                queue.add(column);
            }
        }
        return new Search(fromCell, checkedSurface, null);
    }

    private static Sector surface(ServerLevel level, Plots plots, TradePlots.Home house, BlockPos corner) {
        var end = PlotLayout.sectorEnd(corner);
        if (house != null && house.overlaps(corner.getX(), corner.getZ(), end.getX(), end.getZ())) return null;
        var heights = new int[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                var pos = walkingCell(level, plots, corner.offset(x, 0, z));
                if (pos == null) return null;
                int index = z * SIZE + x, y = pos.getY();
                if (x > 0 && Math.abs(heights[index - 1] - y) > 1
                    || z > 0 && Math.abs(heights[index - SIZE] - y) > 1) return null;
                heights[index] = y;
            }
        }
        return new Sector(corner, heights);
    }

    private static BlockPos walkingCell(ServerLevel level, Plots plots, BlockPos column) {
        if (!level.isLoaded(column) || !level.getWorldBorder().isWithinBounds(column) || !plots.roadAllowed(column))
            return null;
        var pos = Territory.surface(level, column.getX(), column.getZ());
        var ground = level.getBlockState(pos.below());
        if (ground.is(BlockTags.LOGS) || !(ground.is(Blocks.DIRT_PATH) || Access.supported(level, pos))
            || !clearForRoad(level, pos) || !clearForRoad(level, pos.above())) return null;
        return pos;
    }

    private static boolean clearForRoad(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        // Нависающая листва не мешает зарезервировать коридор, который пока не строится.
        return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
            && (state.is(BlockTags.LEAVES) || state.getCollisionShape(level, pos).isEmpty());
    }

    private static List<BlockPos> path(HashMap<BlockPos, BlockPos> fromCell,
            HashMap<BlockPos, Optional<Sector>> sectors, BlockPos last) {
        var cells = new ArrayList<BlockPos>();
        for (var pos = last; pos != null; pos = fromCell.get(pos)) cells.add(sectors.get(pos).orElseThrow().display());
        return List.copyOf(cells.reversed());
    }
}
