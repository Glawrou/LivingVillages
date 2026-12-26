package dev.livingvillages.math.geometry.bounds;

import java.util.List;

/// Результат пересечения областей, содержащий источники, их индексы и общую область.
/// @param <T> Тип области.
/// @param bounds Исходные области в порядке входных данных.
/// @param indices Индексы исходных областей.
/// @param intersection Общая область пересечения.
public record BoundsHit<T>(
        List<T> bounds,
        List<Integer> indices,
        T intersection)
{
    /// Создаёт результат пересечения областей.
    /// @param bounds Пересекающиеся области.
    /// @param indices Индексы областей в исходном массиве.
    /// @param intersection Общая область пересечения.
    public BoundsHit
    {
        bounds = List.copyOf(bounds);
        indices = List.copyOf(indices);

        if (bounds.size() != indices.size())
        {
            throw new IllegalArgumentException("Invalid indices");
        }

        if (bounds.size() < 2)
        {
            throw new IllegalArgumentException("Not enough bounds");
        }
    }

    /// Возвращает количество пересекающихся областей.
    /// @return Количество областей.
    public int count()
    {
        return bounds.size();
    }

    /// Возвращает область по локальному индексу.
    /// @param index Индекс области в результате пересечения.
    /// @return Исходная область.
    public T getBounds(int index)
    {
        return bounds.get(index);
    }

    /// Возвращает исходный индекс области.
    /// @param index Индекс области в результате пересечения.
    /// @return Индекс области в исходном массиве.
    public int getIndex(int index)
    {
        return indices.get(index);
    }

    /// Проверяет участие области в пересечении.
    /// @param index Индекс области в исходном массиве.
    /// @return true, если область участвует в пересечении.
    public boolean containsIndex(int index)
    {
        return indices.contains(index);
    }
}
