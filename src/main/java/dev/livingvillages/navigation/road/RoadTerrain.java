package dev.livingvillages.navigation.road;

import dev.livingvillages.math.terrain.HeightGrid;
import dev.livingvillages.math.vector.Vector2Int;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;

/// Выбирает доступные дорожные клетки мира и кеширует секторы на время одного поиска.
final class RoadTerrain
{
    private static final Vector2Int SIZE = new Vector2Int(PlotLayout.CELL, PlotLayout.CELL);

    private final ServerLevel level;
    private final Plots plots;
    private final TradePlots.Home house;
    private final Map<BlockPos, Optional<RoadSector>> sectors = new HashMap<>();

    RoadTerrain(ServerLevel level, Plots plots, TradePlots.Home house)
    {
        this.level = level;
        this.plots = plots;
        this.house = house;
    }

    Optional<RoadSector> sector(BlockPos corner)
    {
        return sectors.computeIfAbsent(corner, this::sample);
    }

    private Optional<RoadSector> sample(BlockPos corner)
    {
        var end = PlotLayout.sectorEnd(corner);
        if (house != null && house.overlaps(corner.getX(), corner.getZ(), end.getX(), end.getZ()))
        {
            return Optional.empty();
        }
        return HeightGrid.sample(SIZE, offset -> walkingHeight(corner.offset(offset.x(), 0, offset.y())),
                RoadSector.MAX_STEP).map(heights -> new RoadSector(corner, heights));
    }

    private OptionalInt walkingHeight(BlockPos column)
    {
        if (!level.isLoaded(column) || !level.getWorldBorder().isWithinBounds(column) || !plots.roadAllowed(column))
        {
            return OptionalInt.empty();
        }
        var pos = TerrainSurface.above(level, column.getX(), column.getZ());
        var ground = level.getBlockState(pos.below());
        if (ground.is(BlockTags.LOGS) || !Access.supported(level, pos)
                || !clearForRoad(pos) || !clearForRoad(pos.above()))
        {
            return OptionalInt.empty();
        }
        return OptionalInt.of(pos.getY());
    }

    private boolean clearForRoad(BlockPos pos)
    {
        var state = level.getBlockState(pos);
        // Нависающая листва не мешает зарезервировать коридор, который пока не строится.
        return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
                && (state.is(BlockTags.LEAVES) || state.getCollisionShape(level, pos).isEmpty());
    }
}
