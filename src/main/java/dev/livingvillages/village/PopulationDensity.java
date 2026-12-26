package dev.livingvillages.village;

import dev.livingvillages.site.PlotLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

/// Горизонтальное поле плотности одного поселения. Дороги и двор в площадь здания не входят.
public final class PopulationDensity {
    static final int MAX = 64;
    private final BlockPos center;
    private final BlockPos corner;
    private record Building(BlockPos origin, int width) {}
    private final List<Building> buildings = new ArrayList<>();

    /// Создаёт поле плотности с указанным центром деревни.
    /// @param center Центр деревни в координатах мира.
    public PopulationDensity(BlockPos center) {
        this.center = center;
        corner = new BlockPos(center.getX() & ~15, center.getY(), center.getZ() & ~15);
    }

    /// Возвращает сохранённые координаты центра деревни.
    /// @return Центр деревни в блоках мира.
    public BlockPos center() { return center; }
    /// Возвращает начало центрального чанка.
    /// @return Начало центрального чанка в блоках на высоте центра.
    public BlockPos corner() { return corner; }

    /// Добавляет вклад дома по его началу и ширине в блоках.
    /// @param origin Минимальный угол контура дома в блоках.
    /// @param width Ширина и длина дома в блоках.
    public void add(BlockPos origin, int width) { buildings.add(new Building(origin, width)); }

    static BlockPos midpoint(BlockPos origin) {
        return origin.offset(PlotLayout.CENTER, 0, PlotLayout.CENTER);
    }

    boolean outskirts(BlockPos pos) {
        int density = at(pos.getX(), pos.getZ());
        return density >= 1 && density <= 16;
    }

    /// Возвращает плотность от 0 до 64 в указанных горизонтальных координатах мира.
    /// @param x Координата X в блоках.
    /// @param z Координата Z в блоках.
    /// @return Плотность от 0 до 64 включительно.
    public int at(int x, int z) {
        int value = contribution(corner, 16, MAX, x, z);
        if (value == MAX) return MAX;
        for (var building : buildings) {
            value += contribution(building.origin(), building.width(), 16, x, z);
            if (value >= MAX) return MAX;
        }
        return value;
    }

    private static int contribution(BlockPos start, int size, int strength, int x, int z) {
        int dx = Math.max(0, Math.max(start.getX() - x, x - start.getX() - size + 1));
        int dz = Math.max(0, Math.max(start.getZ() - z, z - start.getZ() - size + 1));
        if (dx >= strength || dz >= strength) return 0;
        return strength - (int)Math.min(strength, Math.floor(Math.sqrt(dx * dx + dz * dz)));
    }
}
