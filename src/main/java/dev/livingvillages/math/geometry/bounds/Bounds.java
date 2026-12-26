package dev.livingvillages.math.geometry.bounds;

import dev.livingvillages.math.vector.Vector;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// Контракт неизменяемой ограничивающей области с включённым минимумом и исключённым максимумом.
public interface Bounds<T extends Bounds<T, V>, V extends Vector<V>>
{
    // region Properties

    /// Возвращает минимальную точку области.
    /// @return Минимальная точка включительно.
    V min();

    /// Возвращает максимальную точку области.
    /// @return Максимальная точка исключительно.
    V max();

    // endregion

    // region Validation

    /// Проверяет принадлежность точки области.
    /// @param point Проверяемая точка.
    /// @return true, если область содержит точку.
    boolean contains(V point);

    /// Проверяет полное содержание другой области.
    /// @param other Проверяемая область.
    /// @return true, если область полностью содержит другую область.
    boolean contains(T other);

    /// Проверяет пересечение областей.
    /// @param other Проверяемая область.
    /// @return true, если области имеют общие ячейки.
    boolean intersects(T other);

    /// Проверяет соприкосновение границ областей.
    /// @param other Проверяемая область.
    /// @return true, если области соприкасаются без пересечения.
    boolean touches(T other);

    /// Проверяет принадлежность точки границе области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится на границе.
    boolean isBorder(V point);

    /// Проверяет принадлежность точки углу области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится в углу.
    boolean isCorner(V point);

    /// Проверяет, является ли область пустой.
    /// @return true, если область не содержит ячеек.
    boolean isEmpty();

    // endregion

    // region Group Validation

    /// Проверяет содержание всех переданных областей.
    /// @param others Проверяемые области.
    /// @return true, если все области содержатся в текущей.
    @SuppressWarnings("unchecked")
    default boolean containsAll(T... others)
    {
        for (var other : others)
        {
            if (!contains(other))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет пересечение хотя бы с одной областью.
    /// @param others Проверяемые области.
    /// @return true, если найдено хотя бы одно пересечение.
    @SuppressWarnings("unchecked")
    default boolean intersectsAny(T... others)
    {
        for (var other : others)
        {
            if (intersects(other))
            {
                return true;
            }
        }

        return false;
    }

    /// Проверяет пересечение с каждой переданной областью.
    /// @param others Проверяемые области.
    /// @return true, если текущая область пересекается с каждой.
    @SuppressWarnings("unchecked")
    default boolean intersectsAll(T... others)
    {
        for (var other : others)
        {
            if (!intersects(other))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет наличие пересекающихся пар областей.
    /// @param bounds Проверяемые области.
    /// @return true, если хотя бы две области пересекаются.
    @SafeVarargs
    static <T extends Bounds<T, ?>> boolean hasIntersections(
            T... bounds)
    {
        for (var i = 0; i < bounds.length - 1; i++)
        {
            for (var j = i + 1; j < bounds.length; j++)
            {
                if (bounds[i].intersects(bounds[j]))
                {
                    return true;
                }
            }
        }

        return false;
    }

    /// Проверяет наличие общей области пересечения.
    /// @param bounds Проверяемые области.
    /// @return true, если все области имеют общие ячейки.
    @SafeVarargs
    static <T extends Bounds<T, ?>> boolean hasCommonIntersection(
            T... bounds)
    {
        return bounds.length >= 2
                && !intersectionAll(bounds).isEmpty();
    }

    // endregion

    // region Operations

    /// Возвращает область пересечения.
    /// @param other Область для пересечения.
    /// @return Общая область пересечения.
    T intersection(T other);

    /// Объединяет две области.
    /// @param other Область для объединения.
    /// @return Минимальная область, содержащая обе области.
    T union(T other);

    /// Расширяет область до включения заданной точки.
    /// @param point Точка для включения.
    /// @return Новая ограничивающая область.
    T encapsulate(V point);

    /// Расширяет область по каждой оси.
    /// @param amount Вектор расширения с каждой стороны.
    /// @return Новая расширенная область.
    T expand(V amount);

    /// Сужает область по каждой оси.
    /// @param amount Вектор сужения с каждой стороны.
    /// @return Новая суженная область.
    T shrink(V amount);

    /// Перемещает область без изменения размеров.
    /// @param offset Вектор смещения.
    /// @return Новая перемещённая область.
    T translate(V offset);

    // endregion

    // region Group Operations

    /// Возвращает общую область пересечения.
    /// @param bounds Области для пересечения.
    /// @return Общая область пересечения всех областей.
    @SafeVarargs
    static <T extends Bounds<T, ?>> T intersectionAll(
            T... bounds)
    {
        if (bounds.length == 0)
        {
            throw new IllegalArgumentException("No bounds");
        }

        var result = bounds[0];

        for (var i = 1; i < bounds.length; i++)
        {
            if (result.isEmpty())
            {
                return result;
            }

            result = result.intersection(bounds[i]);
        }

        return result;
    }

    /// Объединяет несколько областей.
    /// @param bounds Области для объединения.
    /// @return Минимальная область, содержащая все области.
    @SafeVarargs
    static <T extends Bounds<T, ?>> T unionAll(T... bounds)
    {
        if (bounds.length == 0)
        {
            throw new IllegalArgumentException("No bounds");
        }

        var result = bounds[0];

        for (var i = 1; i < bounds.length; i++)
        {
            result = result.union(bounds[i]);
        }

        return result;
    }

    // endregion

    // region Intersection Hits

    /// Возвращает результат пересечения двух областей.
    /// @param other Проверяемая область.
    /// @return Результат пересечения или пустой Optional.
    default Optional<BoundsHit<T>> intersectHit(T other)
    {
        var intersection = intersection(other);

        if (intersection.isEmpty())
        {
            return Optional.empty();
        }

        return Optional.of(new BoundsHit<>(
                List.of(self(), other),
                List.of(-1, -1),
                intersection
        ));
    }

    /// Возвращает первое найденное пересечение.
    /// @param others Проверяемые области.
    /// @return Результат первого пересечения или пустой Optional.
    @SuppressWarnings("unchecked")
    default Optional<BoundsHit<T>> intersectFirst(T... others)
    {
        for (var i = 0; i < others.length; i++)
        {
            var intersection = intersection(others[i]);

            if (!intersection.isEmpty())
            {
                return Optional.of(new BoundsHit<>(
                        List.of(self(), others[i]),
                        List.of(-1, i),
                        intersection
                ));
            }
        }

        return Optional.empty();
    }

    /// Возвращает все попарные пересечения с текущей областью.
    /// @param others Проверяемые области.
    /// @return Список найденных пересечений.
    @SuppressWarnings("unchecked")
    default List<BoundsHit<T>> intersectAll(T... others)
    {
        var hits = new ArrayList<BoundsHit<T>>();

        for (var i = 0; i < others.length; i++)
        {
            var intersection = intersection(others[i]);

            if (!intersection.isEmpty())
            {
                hits.add(new BoundsHit<>(
                        List.of(self(), others[i]),
                        List.of(-1, i),
                        intersection
                ));
            }
        }

        return hits;
    }

    /// Возвращает все пересекающиеся пары областей.
    /// @param bounds Проверяемые области.
    /// @return Список попарных пересечений.
    @SafeVarargs
    static <T extends Bounds<T, ?>> List<BoundsHit<T>>
    findIntersections(T... bounds)
    {
        var hits = new ArrayList<BoundsHit<T>>();

        for (var i = 0; i < bounds.length - 1; i++)
        {
            for (var j = i + 1; j < bounds.length; j++)
            {
                var intersection = bounds[i].intersection(bounds[j]);

                if (!intersection.isEmpty())
                {
                    hits.add(new BoundsHit<>(
                            List.of(bounds[i], bounds[j]),
                            List.of(i, j),
                            intersection
                    ));
                }
            }
        }

        return hits;
    }

    /// Возвращает общее пересечение всех переданных областей.
    /// @param bounds Проверяемые области.
    /// @return Результат общего пересечения или пустой Optional.
    @SafeVarargs
    static <T extends Bounds<T, ?>> Optional<BoundsHit<T>>
    findCommonIntersection(T... bounds)
    {
        if (bounds.length < 2)
        {
            return Optional.empty();
        }

        var intersection = intersectionAll(bounds);

        if (intersection.isEmpty())
        {
            return Optional.empty();
        }

        var indices = new ArrayList<Integer>(bounds.length);

        for (var i = 0; i < bounds.length; i++)
        {
            indices.add(i);
        }

        return Optional.of(new BoundsHit<>(
                List.of(bounds),
                indices,
                intersection
        ));
    }

    // endregion

    // region Internal

    /// Возвращает текущий экземпляр области.
    /// @return Текущая область конкретного типа.
    T self();

    // endregion
}