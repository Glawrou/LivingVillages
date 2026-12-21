package dev.livingvillages;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Находит цепочку между ближайшими секторами сохранённой дорожной сети. */
final class RoadRoutes {
    private final Map<BlockPos, BlockPos> sectors = new HashMap<>();
    private final List<BlockPos> corners;
    private final LinkedHashMap<BlockPos, List<BlockPos>> byDistance = new LinkedHashMap<>(16, .75f, true);

    RoadRoutes(List<BlockPos> corners) {
        this.corners = corners;
        for (var pos : corners) sectors.put(pos.atY(0), pos);
    }

    List<BlockPos> corners() { return corners; }

    List<BlockPos> nearFirst(BlockPos point) {
        var sorted = byDistance.get(point);
        if (sorted != null) return sorted;
        sorted = corners.stream().sorted(Comparator.<BlockPos>comparingDouble(point::distSqr)
            .thenComparingLong(BlockPos::asLong)).toList();
        if (byDistance.size() >= 16) byDistance.pollFirstEntry();
        byDistance.put(point.immutable(), sorted);
        return sorted;
    }

    boolean frontage(BlockPos exit) {
        var key = PlotLayout.sectorCorner(exit).atY(0);
        var road = sectors.get(key);
        return road != null && (Math.abs(road.getY() - exit.getY()) <= 1 || sectors.size() != corners.size()
            && corners.stream().anyMatch(pos -> pos.atY(0).equals(key) && Math.abs(pos.getY() - exit.getY()) <= 1));
    }

    BlockPos nearest(BlockPos point) {
        var center = point.offset(-1, 0, -1);
        return sectors.values().stream().min(Comparator.<BlockPos>comparingDouble(center::distSqr)
            .thenComparingLong(BlockPos::asLong)).orElse(null);
    }

    long[] between(BlockPos start, BlockPos goal) {
        var origin = start.atY(0);
        var end = goal.atY(0);
        var parents = new HashMap<BlockPos, BlockPos>();
        var pending = new ArrayDeque<BlockPos>();
        parents.put(origin, null);
        pending.add(origin);
        while (!pending.isEmpty()) {
            var current = pending.remove();
            if (current.equals(end)) {
                var path = new ArrayList<BlockPos>();
                for (var pos = end; pos != null; pos = parents.get(pos)) path.add(sectors.get(pos).offset(1, 0, 1));
                return path.reversed().stream().mapToLong(BlockPos::asLong).toArray();
            }
            for (var side : Direction.Plane.HORIZONTAL) {
                var pos = current.relative(side, PlotLayout.CELL);
                var next = sectors.get(pos);
                if (next == null || parents.containsKey(pos)
                    || Math.abs(sectors.get(current).getY() - next.getY()) > PlotLayout.CELL) continue;
                parents.put(pos, current);
                pending.add(pos);
            }
        }
        return new long[0];
    }
}
