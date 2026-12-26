package dev.livingvillages.site;

import dev.livingvillages.math.geometry.bounds.Bounds2Int;
import dev.livingvillages.math.vector.Vector2Int;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;

/// Геометрия дома с передней полосой дороги и задней площадкой.
/// @param origin начало плана в координатах мира
/// @param turn индекс поворота от 0 до 3
public record PlotLayout(BlockPos origin, int turn) {
    /// Ширина дорожного сектора в блоках.
    public static final int CELL = 3;
    /// Ширина дома лесоруба в блоках.
    public static final int SIZE = 3 * CELL;
    /// Координата центрального блока дома по локальным осям X и Z.
    public static final int CENTER = SIZE / 2;

    /// Читает начало участка и индекс поворота из состояния жителя.
    /// @param data Состояние жителя.
    /// @return План участка в координатах мира.
    public static PlotLayout of(CompoundTag data) {
        return new PlotLayout(BlockPos.of(data.getLongOr("plot", 0)), data.getIntOr("rotation", 0));
    }

    /// Округляет координату вниз до начала дорожного сектора.
    /// @param coordinate Координата X или Z в блоках.
    /// @return Координата начала сектора в блоках.
    public static int align(int coordinate) {
        return Math.floorDiv(coordinate, CELL) * CELL;
    }

    /// Возвращает начало сектора, содержащего указанную точку.
    /// @param pos Позиция в блоках мира.
    /// @return Начало сектора на высоте переданной позиции.
    public static BlockPos sectorCorner(BlockPos pos) {
        return new BlockPos(align(pos.getX()), pos.getY(), align(pos.getZ()));
    }

    /// Возвращает последнюю клетку сектора с указанным началом.
    /// @param corner Начало сектора в блоках мира.
    /// @return Последняя клетка сектора по X и Z включительно.
    public static BlockPos sectorEnd(BlockPos corner) { return corner.offset(CELL - 1, 0, CELL - 1); }

    static BlockPos rotate(BlockPos local, Rotation rotation) {
        return local.offset(-CENTER, 0, -CENTER).rotate(rotation).offset(CENTER, 0, CENTER);
    }

    /// Преобразует локальные координаты в блоки мира с учётом поворота дома.
    /// @param x Локальная координата X в блоках.
    /// @param y Локальная высота в блоках.
    /// @param z Локальная координата Z в блоках.
    /// @return Позиция блока в мире после поворота.
    public BlockPos at(int x, int y, int z) {
        return origin.offset(rotate(new BlockPos(x, y, z), Rotation.values()[turn]));
    }

    /// Находит отметку верстака после поворота плана.
    /// @return Позиция верстака в блоках мира.
    public BlockPos bench() { return at(1, 0, 10); }
    /// Находит отметку зоны хранения после поворота плана.
    /// @return Позиция блока хранилища.
    public BlockPos store() { return at(3, 0, 10); }
    /// Находит точку соединения участка с дорогой.
    /// @return Положение ног у дорожного подхода.
    public BlockPos roadEntrance() { return at(5, 0, -2); }

    /// Проверяет принадлежность столбца передней полосе дороги.
    /// @param x Координата X в блоках.
    /// @param z Координата Z в блоках.
    /// @return true, если X и Z лежат в дорожной полосе.
    public boolean roadContains(int x, int z) {
        var center = roadEntrance();
        return turn % 2 == 0
            ? x >= origin.getX() && x < origin.getX() + SIZE && Math.abs(z - center.getZ()) <= 1
            : z >= origin.getZ() && z < origin.getZ() + SIZE && Math.abs(x - center.getX()) <= 1;
    }

    /// Проверяет, дублирует ли сектор переднюю полосу.
    /// @param corner Начало дорожного сектора в блоках мира.
    /// @return true для параллельного сектора рядом с участком.
    public boolean parallelRoadSector(BlockPos corner) {
        var center = corner.offset(1, 0, 1);
        var inward = Rotation.values()[turn].rotate(Direction.SOUTH);
        var beside = center.relative(inward, CELL);
        return roadContains(beside.getX(), beside.getZ()) && !sectorCorner(beside).atY(0).equals(sectorCorner(roadEntrance()).atY(0));
    }
    /// Возвращает нижнюю границу участка по X.
    /// @return Минимальная координата X включительно, в блоках.
    public int minX() { return origin.getX() - (turn % 2 == 0 ? 0 : CELL); }
    /// Возвращает нижнюю границу участка по Z.
    /// @return Минимальная координата Z включительно, в блоках.
    public int minZ() { return origin.getZ() - (turn % 2 == 0 ? CELL : 0); }
    /// Возвращает верхнюю границу участка по X.
    /// @return Максимальная координата X включительно, в блоках.
    public int maxX() { return origin.getX() + SIZE - 1 + (turn % 2 == 0 ? 0 : CELL); }
    /// Возвращает верхнюю границу участка по Z.
    /// @return Максимальная координата Z включительно, в блоках.
    public int maxZ() { return origin.getZ() + SIZE - 1 + (turn % 2 == 0 ? CELL : 0); }

    /// Проверяет принадлежность блока горизонтальным границам участка.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true, если X и Z находятся внутри участка.
    public boolean contains(BlockPos pos) {
        return pos.getX() >= minX() && pos.getX() <= maxX() && pos.getZ() >= minZ() && pos.getZ() <= maxZ();
    }

    /// Проверяет принадлежность блока участку с запасом по обеим горизонтальным осям.
    /// @param p Проверяемая позиция в блоках мира.
    /// @param margin Добавочный запас вокруг участка в блоках.
    /// @return true, если X и Z лежат в расширенных границах.
    public boolean near(BlockPos p, int margin) {
        return p.getX() >= minX() - margin && p.getX() <= maxX() + margin
            && p.getZ() >= minZ() - margin && p.getZ() <= maxZ() + margin;
    }

    /// Возвращает горизонтальный контур участка вместе с его передней полосой.
    /// @return Область участка по осям X и Z с исключённым максимумом.
    public Bounds2Int footprint() {
        return new Bounds2Int(new Vector2Int(minX(), minZ()), new Vector2Int(maxX() + 1, maxZ() + 1));
    }

    /// Строит контур квадратного участка по началу и ширине.
    /// @param origin Начало участка в блоках мира. Высота не учитывается.
    /// @param width Ширина и длина области в блоках.
    /// @return Квадрат по осям X и Z с исключённым максимумом.
    /// @throws IllegalArgumentException Если ширина отрицательна.
    public static Bounds2Int squareFootprint(BlockPos origin, int width) {
        return Bounds2Int.fromMinSize(new Vector2Int(origin.getX(), origin.getZ()), new Vector2Int(width, width));
    }

    boolean overlaps(PlotLayout other) {
        return minX() <= other.maxX() && maxX() >= other.minX() && minZ() <= other.maxZ() && maxZ() >= other.minZ();
    }
}
