package dev.livingvillages;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;

/** Ищет проходимый дорожный коридор из секторов 3 × 3 с поворотами на 90 градусов. */
final class RoadPlanner {
    private static final int SIZE = PlotLayout.CELL;
    private static final int LAST = SIZE - 1;
    private static final int DETOUR = 3 * SIZE;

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

    static List<BlockPos> connect(ServerLevel level, Plots plots, TradePlots.Home house, BlockPos from, BlockPos to) {
        var start = PlotLayout.sectorCorner(from).atY(0);
        var end = PlotLayout.sectorCorner(to).atY(0);
        var first = surface(level, plots, house, start);
        var last = start.equals(end) ? first : surface(level, plots, house, end);
        if (first == null || last == null || Math.abs(first.height(from) - from.getY()) > 1
            || Math.abs(last.height(to) - to.getY()) > 1) return List.of();
        int minX = Math.min(start.getX(), end.getX()) - DETOUR;
        int maxX = Math.max(start.getX(), end.getX()) + DETOUR;
        int minZ = Math.min(start.getZ(), end.getZ()) - DETOUR;
        int maxZ = Math.max(start.getZ(), end.getZ()) + DETOUR;
        var queue = new ArrayDeque<BlockPos>();
        var fromCell = new HashMap<BlockPos, BlockPos>();
        var checkedSurface = new HashMap<BlockPos, Optional<Sector>>();
        checkedSurface.put(start, Optional.of(first));
        checkedSurface.put(end, Optional.of(last));
        queue.add(start);
        fromCell.put(start, null);
        while (!queue.isEmpty()) {
            var pos = queue.removeFirst();
            if (pos.equals(end)) return path(fromCell, checkedSurface, pos);
            var sector = checkedSurface.get(pos).orElseThrow();
            for (var direction : Direction.Plane.HORIZONTAL) {
                var column = pos.relative(direction, SIZE);
                if (column.getX() < minX || column.getX() > maxX || column.getZ() < minZ || column.getZ() > maxZ
                    || fromCell.containsKey(column))
                    continue;
                var next = checkedSurface.computeIfAbsent(column, key -> Optional.ofNullable(surface(level, plots, house, key)))
                    .orElse(null);
                if (next == null || !sector.connects(next, direction)) continue;
                fromCell.put(column, pos);
                queue.add(column);
            }
        }
        return List.of();
    }

    private static Sector surface(ServerLevel level, Plots plots, TradePlots.Home house, BlockPos corner) {
        var end = PlotLayout.sectorEnd(corner);
        if (house.overlaps(corner.getX(), corner.getZ(), end.getX(), end.getZ())) return null;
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
        if (!level.isLoaded(column) || !level.getWorldBorder().isWithinBounds(column) || plots.protectedAt(column))
            return null;
        var pos = Territory.surface(level, column.getX(), column.getZ());
        if (level.getBlockState(pos.below()).is(BlockTags.LOGS) || !Access.stand(level, pos)) return null;
        return pos;
    }

    private static List<BlockPos> path(HashMap<BlockPos, BlockPos> fromCell,
            HashMap<BlockPos, Optional<Sector>> sectors, BlockPos last) {
        var cells = new ArrayList<BlockPos>();
        for (var pos = last; pos != null; pos = fromCell.get(pos)) cells.add(sectors.get(pos).orElseThrow().display());
        return List.copyOf(cells.reversed());
    }
}
