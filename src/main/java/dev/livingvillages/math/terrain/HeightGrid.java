package dev.livingvillages.math.terrain;

import dev.livingvillages.math.matrix.Matrix2DInt;
import dev.livingvillages.math.vector.Vector2Int;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;

/// Неизменяемая сетка целых высот, проверенная по соседству через общую сторону.
public final class HeightGrid
{
    private final Matrix2DInt heights;

    private HeightGrid(Matrix2DInt heights)
    {
        this.heights = heights;
    }

    /// Заполняет сетку по строкам и проверяет перепад между соседними клетками.
    /// @param size Положительные размеры по двум осям.
    /// @param sampler Возвращает высоту по локальным координатам от нуля или пустой результат при недоступности.
    /// @param maxStep Допустимый перепад между соседями в единицах высоты.
    /// @return Сетка либо пустой результат при недоступной клетке или слишком большом перепаде.
    /// @throws IllegalArgumentException Если один из размеров неположителен или перепад отрицателен.
    public static Optional<HeightGrid> sample(
            Vector2Int size,
            Function<Vector2Int, OptionalInt> sampler,
            int maxStep)
    {
        if (size.x() <= 0 || size.y() <= 0 || maxStep < 0)
        {
            throw new IllegalArgumentException("Expected a positive grid size and a nonnegative step");
        }
        var heights = new Matrix2DInt(size);
        for (int y = 0; y < size.y(); y++)
        {
            for (int x = 0; x < size.x(); x++)
            {
                var sample = sampler.apply(new Vector2Int(x, y));
                if (sample.isEmpty())
                {
                    return Optional.empty();
                }
                int height = sample.getAsInt();
                if ((x > 0 && !withinStep(heights.get(x - 1, y), height, maxStep))
                        || (y > 0 && !withinStep(heights.get(x, y - 1), height, maxStep)))
                {
                    return Optional.empty();
                }
                heights.set(x, y, height);
            }
        }
        return Optional.of(new HeightGrid(heights));
    }

    /// Возвращает высоту клетки сетки.
    /// @param position Локальные координаты клетки от нуля.
    /// @return Высота в единицах, использованных при выборке.
    /// @throws IndexOutOfBoundsException Если клетка лежит за пределами сетки.
    public int heightAt(Vector2Int position)
    {
        return heights.get(position);
    }

    /// Проверяет попарный перепад высот на общем краю двух смежных сеток.
    /// @param other Сетка по указанную сторону от текущей.
    /// @param side Сторона текущей сетки, обращённая к соседней.
    /// @param maxStep Допустимый перепад в единицах высоты.
    /// @return true, если края одинаковой длины и ни одна пара клеток не превышает допустимый перепад.
    /// @throws IllegalArgumentException Если допустимый перепад отрицателен.
    public boolean connects(HeightGrid other, GridSide side, int maxStep)
    {
        if (maxStep < 0)
        {
            throw new IllegalArgumentException("Expected a nonnegative step");
        }
        int length = edgeLength(side);
        if (length != other.edgeLength(side))
        {
            return false;
        }
        var opposite = side.opposite();
        for (int i = 0; i < length; i++)
        {
            if (!withinStep(edge(side, i), other.edge(opposite, i), maxStep))
            {
                return false;
            }
        }
        return true;
    }

    private int edgeLength(GridSide side)
    {
        return side.runsAlongX() ? heights.width() : heights.height();
    }

    private int edge(GridSide side, int i)
    {
        return switch (side)
        {
            case NORTH -> heights.get(i, 0);
            case EAST -> heights.get(heights.width() - 1, i);
            case SOUTH -> heights.get(i, heights.height() - 1);
            case WEST -> heights.get(0, i);
        };
    }

    private static boolean withinStep(int left, int right, int maxStep)
    {
        return Math.abs((long) left - right) <= maxStep;
    }
}
