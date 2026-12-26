package dev.livingvillages.navigation.road;

import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.site.PlotLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/// Находит цепочку между ближайшими секторами сохранённой дорожной сети.
public final class RoadRoutes {
    private final Map<BlockPos, BlockPos> sectors = new HashMap<>();
    private final List<BlockPos> corners;
    private final LinkedHashMap<BlockPos, List<BlockPos>> byDistance = new LinkedHashMap<>(16, .75f, true);

    /// Создаёт граф из координат начала дорожных секторов и их высот.
    /// @param corners Координаты начала каждого сектора с высотой его центра.
    public RoadRoutes(List<BlockPos> corners) {
        this.corners = corners.stream().map(BlockPos::immutable).toList();
        for (var pos : this.corners) sectors.put(pos.atY(0), pos);
    }

    /// Возвращает начала дорожных секторов.
    /// @return Неизменяемый список начал секторов.
    public List<BlockPos> corners() { return corners; }

    /// Возвращает начало каждого сектора в порядке расстояния до точки.
    /// @param point Точка отсчёта в блоках мира.
    /// @return Неизменяемый список секторов от ближайших к дальним.
    public List<BlockPos> nearFirst(BlockPos point) {
        var sorted = byDistance.get(point);
        if (sorted != null) return sorted;
        sorted = corners.stream().sorted(Comparator.<BlockPos>comparingDouble(point::distSqr)
            .thenComparingLong(BlockPos::asLong)).toList();
        if (byDistance.size() >= 16) byDistance.pollFirstEntry();
        byDistance.put(point.immutable(), sorted);
        return sorted;
    }

    /// Проверяет наличие сектора у выхода с перепадом не больше одного блока.
    /// @param exit Положение ног у выхода в блоках мира.
    /// @return true, если подходящий сектор покрывает выход.
    public boolean frontage(BlockPos exit) {
        var key = PlotLayout.sectorCorner(exit).atY(0);
        var road = sectors.get(key);
        return road != null && (Math.abs(road.getY() - exit.getY()) <= 1 || sectors.size() != corners.size()
            && corners.stream().anyMatch(pos -> pos.atY(0).equals(key) && Math.abs(pos.getY() - exit.getY()) <= 1));
    }

    /// Возвращает ближайший сектор к точке или null для пустой сети.
    /// @param point Точка отсчёта в блоках мира.
    /// @return Начало ближайшего сектора с высотой его центра.
    public BlockPos nearest(BlockPos point) {
        var center = point.offset(-1, 0, -1);
        return sectors.values().stream().min(Comparator.<BlockPos>comparingDouble(center::distSqr)
            .thenComparingLong(BlockPos::asLong)).orElse(null);
    }

    /// Ищет путь между двумя секторами сохранённой сети.
    /// @param start Начало входного сектора. Высота не участвует в поиске по индексу.
    /// @param goal Начало выходного сектора. Высота не участвует в поиске по индексу.
    /// @return Упакованные центры секторов в порядке движения или пустой массив.
    public long[] between(BlockPos start, BlockPos goal) {
        var origin = start.atY(0);
        var end = goal.atY(0);
        if (!sectors.containsKey(origin) || !sectors.containsKey(end)) return new long[0];
        var search = BreadthFirstSearch.search(origin, this::neighbors, end::equals);
        return search.pathTo(end).stream().map(sectors::get).mapToLong(pos -> pos.offset(1, 0, 1).asLong()).toArray();
    }

    private List<BlockPos> neighbors(BlockPos current) {
        var result = new ArrayList<BlockPos>(4);
        int height = sectors.get(current).getY();
        for (var side : Direction.Plane.HORIZONTAL) {
            var pos = current.relative(side, PlotLayout.CELL);
            var next = sectors.get(pos);
            if (next != null && Math.abs(height - next.getY()) <= PlotLayout.CELL) result.add(pos);
        }
        return result;
    }
}
