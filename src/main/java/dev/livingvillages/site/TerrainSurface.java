package dev.livingvillages.site;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/// Читает поверхность и проверяет заменяемость растительности в мире Minecraft.
public final class TerrainSurface
{
    private TerrainSurface() {}

    /// Находит первую клетку над поверхностью с помощью карты высот без учёта листвы.
    /// @param level Серверное измерение.
    /// @param x Координата X столбца в блоках.
    /// @param z Координата Z столбца в блоках.
    /// @return Координаты клетки над поверхностью в блоках.
    public static BlockPos above(ServerLevel level, int x, int z)
    {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    /// Проверяет, допускает ли клетка расчистку под работу с грунтом.
    /// @param level Серверное измерение.
    /// @param pos Координаты проверяемого блока.
    /// @return true для загруженной клетки с расчищаемой растительностью и без жидкости.
    public static boolean replaceable(ServerLevel level, BlockPos pos)
    {
        return level.isLoaded(pos) && SiteClearance.vegetation(level.getBlockState(pos))
                && level.getFluidState(pos).isEmpty();
    }
}
