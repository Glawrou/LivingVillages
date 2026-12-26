package dev.livingvillages.math.geometry;

import dev.livingvillages.math.vector.Vector2Int;

/// Нумерует точки целочисленной сетки по квадратным кольцам вокруг начала координат.
public final class SquareSpiral
{
    private SquareSpiral() {}

    /// Возвращает смещение по порядковому номеру точки.
    /// Начальная точка совпадает с нулём. Каждое кольцо начинается у северо-западного угла.
    /// @param index Номер точки начиная с нуля.
    /// @return Смещение по осям X и Y от начала координат.
    /// @throws IllegalArgumentException Если номер отрицателен.
    public static Vector2Int offset(int index)
    {
        if (index < 0)
        {
            throw new IllegalArgumentException("Negative spiral index");
        }
        if (index == 0)
        {
            return Vector2Int.ZERO;
        }
        int ring = (int) Math.ceil((Math.sqrt(index + 1.0) - 1) / 2);
        int side = ring * 2;
        int offset = (int) (index - (long) (side - 1) * (side - 1));
        int along = offset % side;
        return switch (offset / side)
        {
            case 0 -> new Vector2Int(along - ring, -ring);
            case 1 -> new Vector2Int(ring, along - ring);
            case 2 -> new Vector2Int(ring - along, ring);
            default -> new Vector2Int(-ring, ring - along);
        };
    }
}
