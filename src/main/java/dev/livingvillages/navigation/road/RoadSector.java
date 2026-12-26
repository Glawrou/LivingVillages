package dev.livingvillages.navigation.road;

import dev.livingvillages.math.terrain.GridSide;
import dev.livingvillages.math.terrain.HeightGrid;
import dev.livingvillages.math.vector.Vector2Int;
import dev.livingvillages.site.PlotLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/// Привязывает сетку высот одного дорожного сектора к координатам Minecraft.
record RoadSector(BlockPos corner, HeightGrid heights)
{
    static final int MAX_STEP = 1;
    private static final int CENTER = PlotLayout.CELL / 2;
    private static final Vector2Int CENTER_CELL = new Vector2Int(CENTER, CENTER);

    boolean reaches(BlockPos feet)
    {
        var cell = new Vector2Int(feet.getX() - corner.getX(), feet.getZ() - corner.getZ());
        return Math.abs(heights.heightAt(cell) - feet.getY()) <= MAX_STEP;
    }

    BlockPos display()
    {
        return corner.atY(heights.heightAt(CENTER_CELL));
    }

    boolean connects(RoadSector other, Direction direction)
    {
        var side = switch (direction)
        {
            case NORTH -> GridSide.NORTH;
            case SOUTH -> GridSide.SOUTH;
            case WEST -> GridSide.WEST;
            case EAST -> GridSide.EAST;
            default -> throw new IllegalArgumentException("Expected a horizontal direction");
        };
        return heights.connects(other.heights, side, MAX_STEP);
    }
}
