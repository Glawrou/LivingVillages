package dev.livingvillages.math.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// Хранит кратчайшие пути от одной вершины в невзвешенном графе.
/// @param <N> Тип вершины.
public final class SearchTree<N>
{
    private final N start;
    private final Map<N, N> parents;
    private final N goal;

    SearchTree(N start, Map<N, N> parents, N goal)
    {
        this.start = start;
        this.parents = parents;
        this.goal = goal;
    }

    /// Возвращает первую вершину, удовлетворившую условию остановки.
    /// @return Цель или пустой результат.
    public Optional<N> goal()
    {
        return Optional.ofNullable(goal);
    }

    /// Возвращает множество вершин в порядке обнаружения.
    /// @return Представление множества, доступное для чтения.
    public Set<N> nodes()
    {
        return Collections.unmodifiableSet(parents.keySet());
    }

    /// Восстанавливает путь от начальной вершины до указанной цели.
    /// @param end Конечная вершина.
    /// @return Неизменяемый путь с обоими концами либо пустой список, если вершина не обнаружена.
    public List<N> pathTo(N end)
    {
        if (!parents.containsKey(end))
        {
            return List.of();
        }
        var path = new ArrayList<N>();
        for (var node = end; !node.equals(start); node = parents.get(node))
        {
            path.add(node);
        }
        path.add(start);
        return List.copyOf(path.reversed());
    }
}
