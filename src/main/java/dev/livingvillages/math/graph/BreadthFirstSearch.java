package dev.livingvillages.math.graph;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/// Обходит рёбра единичной стоимости в порядке удаления от начальной вершины.
public final class BreadthFirstSearch
{
    private BreadthFirstSearch() {}

    /// Строит дерево путей, останавливаясь на первой цели в порядке обхода.
    /// @param <N> Тип вершины с устойчивыми equals и hashCode.
    /// @param start Начальная вершина, обязательна.
    /// @param successors Исходящие соседи вершины в порядке предпочтения. Список и его элементы не могут быть null.
    /// @param goal Условие остановки. Для полного обхода передайте условие, всегда возвращающее false.
    /// @return Дерево обнаруженных вершин и первая извлечённая цель, если она найдена.
    public static <N> SearchTree<N> search(
            N start,
            Function<N, ? extends Iterable<N>> successors,
            Predicate<N> goal)
    {
        return search(start, (node, discovered) -> successors.apply(node), goal, Integer.MAX_VALUE);
    }

    /// Строит дерево путей с ограничением числа обнаруженных вершин.
    /// Перед обработкой следующей вершины проверяет предел. Один обход соседей может превысить предел.
    /// @param <N> Тип вершины с устойчивыми equals и hashCode.
    /// @param start Начальная вершина. Она всегда включается в дерево.
    /// @param successors Возвращает соседей по порядку. Второй аргумент проверяет, обнаружена ли вершина.
    /// Проверку можно использовать только во время получения соседей текущей вершины.
    /// @param goal Условие, проверяемое для каждой извлечённой вершины.
    /// @param maxDiscovered Максимум обнаруженных вершин, при котором обход может продолжиться.
    /// @return Дерево обнаруженных вершин и извлечённая цель, если она найдена до остановки.
    /// @throws IllegalArgumentException Если предел отрицателен.
    public static <N> SearchTree<N> search(
            N start,
            BiFunction<N, Predicate<N>, ? extends Iterable<N>> successors,
            Predicate<N> goal,
            int maxDiscovered)
    {
        if (maxDiscovered < 0)
        {
            throw new IllegalArgumentException("Negative search limit");
        }
        var parents = new LinkedHashMap<N, N>();
        Predicate<N> discovered = parents::containsKey;
        var pending = new ArrayDeque<N>();
        pending.add(Objects.requireNonNull(start));
        parents.put(start, start);
        while (!pending.isEmpty() && parents.size() <= maxDiscovered)
        {
            var current = pending.removeFirst();
            if (goal.test(current))
            {
                return new SearchTree<>(start, parents, current);
            }
            for (var next : successors.apply(current, discovered))
            {
                if (parents.putIfAbsent(Objects.requireNonNull(next), current) == null)
                {
                    pending.addLast(next);
                }
            }
        }
        return new SearchTree<>(start, parents, null);
    }
}
