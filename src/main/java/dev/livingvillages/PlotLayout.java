package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;

/** Геометрия дома с передней полосой дороги и задней площадкой.
 * @param origin начало плана в координатах мира
 * @param turn индекс поворота от 0 до 3
 */
public record PlotLayout(BlockPos origin, int turn) {
    /** Ширина дорожного сектора в блоках. */
    public static final int CELL = 3;
    /** Ширина дома лесоруба в блоках. */
    public static final int SIZE = 3 * CELL;
    static final int CENTER = SIZE / 2;

    static PlotLayout of(CompoundTag data) {
        return new PlotLayout(BlockPos.of(data.getLongOr("plot", 0)), data.getIntOr("rotation", 0));
    }

    static int align(int coordinate) {
        return Math.floorDiv(coordinate, CELL) * CELL;
    }

    /** Возвращает начало сектора, содержащего указанную точку. */
    public static BlockPos sectorCorner(BlockPos pos) {
        return new BlockPos(align(pos.getX()), pos.getY(), align(pos.getZ()));
    }

    /** Возвращает последнюю клетку сектора с указанным началом. */
    public static BlockPos sectorEnd(BlockPos corner) { return corner.offset(CELL - 1, 0, CELL - 1); }

    static BlockPos rotate(BlockPos local, Rotation rotation) {
        return local.offset(-CENTER, 0, -CENTER).rotate(rotation).offset(CENTER, 0, CENTER);
    }

    /** Преобразует локальные координаты в блоки мира с учётом поворота дома. */
    public BlockPos at(int x, int y, int z) {
        return origin.offset(rotate(new BlockPos(x, y, z), Rotation.values()[turn]));
    }

    BlockPos bench() { return at(1, 0, 10); }
    BlockPos store() { return at(3, 0, 10); }
    BlockPos roadEntrance() { return at(5, 0, -2); }

    boolean roadContains(int x, int z) {
        var center = roadEntrance();
        return turn % 2 == 0
            ? x >= origin.getX() && x < origin.getX() + SIZE && Math.abs(z - center.getZ()) <= 1
            : z >= origin.getZ() && z < origin.getZ() + SIZE && Math.abs(x - center.getX()) <= 1;
    }

    boolean parallelRoadSector(BlockPos corner) {
        var center = corner.offset(1, 0, 1);
        var inward = Rotation.values()[turn].rotate(Direction.SOUTH);
        var beside = center.relative(inward, CELL);
        return roadContains(beside.getX(), beside.getZ()) && !sectorCorner(beside).atY(0).equals(sectorCorner(roadEntrance()).atY(0));
    }
    int minX() { return origin.getX() - (turn % 2 == 0 ? 0 : CELL); }
    int minZ() { return origin.getZ() - (turn % 2 == 0 ? CELL : 0); }
    int maxX() { return origin.getX() + SIZE - 1 + (turn % 2 == 0 ? 0 : CELL); }
    int maxZ() { return origin.getZ() + SIZE - 1 + (turn % 2 == 0 ? CELL : 0); }

    boolean contains(BlockPos pos) {
        return pos.getX() >= minX() && pos.getX() <= maxX() && pos.getZ() >= minZ() && pos.getZ() <= maxZ();
    }

    boolean near(BlockPos p, int margin) {
        return p.getX() >= minX() - margin && p.getX() <= maxX() + margin
            && p.getZ() >= minZ() - margin && p.getZ() <= maxZ() + margin;
    }

    boolean overlaps(PlotLayout other) {
        return minX() <= other.maxX() && maxX() >= other.minX() && minZ() <= other.maxZ() && maxZ() >= other.minZ();
    }
}
