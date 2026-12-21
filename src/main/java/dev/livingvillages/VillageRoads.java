package dev.livingvillages;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** Сохраняет коридоры дорог деревни и защищает их от застройки и посадок. */
final class VillageRoads {
    private static final int SIZE = PlotLayout.CELL;
    private static final int LAST = SIZE - 1;
    private final Set<Long> columns = new HashSet<>();

    void index(CompoundTag routes) {
        for (long sector : sectors(routes)) index(BlockPos.of(sector));
    }

    private void index(BlockPos sector) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) columns.add(sector.offset(x, -sector.getY(), z).asLong());
        }
    }

    void save(CompoundTag village, BlockPos house, List<BlockPos> path) {
        var routes = village.getCompoundOrEmpty("roadSectors");
        var key = Long.toString(house.asLong());
        routes.putLongArray(key, path.stream().mapToLong(BlockPos::asLong).toArray());
        village.put("roadSectors", routes);
        village.getCompoundOrEmpty("roads").remove(key);
        for (var corner : path) index(corner);
    }

    static long[] sectors(CompoundTag routes) {
        return routes.keySet().stream()
            .flatMapToLong(key -> Arrays.stream(routes.getLongArray(key).orElseThrow())).toArray();
    }

    static boolean nearSector(BlockPos corner, BlockPos pos, int radius) {
        return pos.getX() >= corner.getX() - radius && pos.getX() <= corner.getX() + LAST + radius
            && pos.getZ() >= corner.getZ() - radius && pos.getZ() <= corner.getZ() + LAST + radius;
    }

    boolean intersects(int minX, int minZ, int maxX, int maxZ) {
        for (long cell : columns) {
            var pos = BlockPos.of(cell);
            if (pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ) return true;
        }
        return false;
    }

    boolean near(BlockPos pos, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (columns.contains(pos.offset(x, -pos.getY(), z).asLong())) return true;
            }
        }
        return false;
    }
}
