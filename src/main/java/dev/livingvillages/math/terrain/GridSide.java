package dev.livingvillages.math.terrain;

/// Сторона прямоугольной сетки, где X растёт на восток, а Y на юг.
public enum GridSide
{
    /// Северная сторона с минимальной координатой Y.
    NORTH,
    /// Восточная сторона с максимальной координатой X.
    EAST,
    /// Южная сторона с максимальной координатой Y.
    SOUTH,
    /// Западная сторона с минимальной координатой X.
    WEST;

    GridSide opposite()
    {
        return switch (this)
        {
            case NORTH -> SOUTH;
            case EAST -> WEST;
            case SOUTH -> NORTH;
            case WEST -> EAST;
        };
    }

    boolean runsAlongX()
    {
        return this == NORTH || this == SOUTH;
    }
}
