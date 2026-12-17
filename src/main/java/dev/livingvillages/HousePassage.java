package dev.livingvillages;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;

/** Отделяет комнаты от двора по этажам чертежа и соединяет вход с полосой дороги. */
final class HousePassage {
    private final PlotLayout lot;
    private final BlockPos roadMin;
    private final BlockPos roadMax;
    private final LongOpenHashSet rooms = new LongOpenHashSet();
    private BlockPos door;
    private Direction inward;
    private boolean present;
    private int tier;

    HousePassage(PlotLayout lot) {
        this.lot = lot;
        var a = lot.at(0, 0, -PlotLayout.CELL);
        var b = lot.at(PlotLayout.SIZE - 1, 0, -1);
        roadMin = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()));
        roadMax = new BlockPos(Math.max(a.getX(), b.getX()), a.getY(), Math.max(a.getZ(), b.getZ()));
    }

    int tier() { return tier; }

    void update(ServerLevel level, Blueprint home) {
        tier = home.tier();
        door = lot.origin().offset(home.entry());
        inward = home.rotation().rotate(Direction.SOUTH);
        present = level.isLoaded(door) && level.getBlockState(door).getBlock() instanceof DoorBlock;
        rooms.clear();
        // У комнаты есть пол и перекрытие. Свес крыши над двором сам по себе комнатой не считается.
        var ceiling = new int[PlotLayout.SIZE * PlotLayout.SIZE];
        java.util.Arrays.fill(ceiling, Integer.MIN_VALUE);
        for (var part : home.parts()) {
            if (part.state().isAir()) continue;
            var p = part.offset();
            int column = p.getZ() * PlotLayout.SIZE + p.getX();
            ceiling[column] = Math.max(ceiling[column], p.getY());
        }
        for (var part : home.parts()) {
            if (part.state().isAir()) continue;
            var p = part.offset();
            if (ceiling[p.getZ() * PlotLayout.SIZE + p.getX()] >= p.getY() + 3)
                rooms.add(lot.origin().offset(p).above().asLong());
        }
    }

    boolean doorChanged(ServerLevel level, BlockPos pos) {
        if (!pos.equals(door)) return false;
        boolean exists = level.getBlockState(pos).getBlock() instanceof DoorBlock;
        if (present == exists) return false;
        present = exists;
        return true;
    }

    int preference(int x, int y, int z) {
        if (Math.abs(y - lot.origin().getY()) <= 1) {
            if (x >= roadMin.getX() && x <= roadMax.getX() && z >= roadMin.getZ() && z <= roadMax.getZ()) return 100;
            if (present) {
                int dx = x - door.getX(), dz = z - door.getZ();
                int depth = dx * inward.getStepX() + dz * inward.getStepZ();
                if (dx * inward.getStepZ() == dz * inward.getStepX() && depth <= 1
                    && x >= lot.origin().getX() && x < lot.origin().getX() + PlotLayout.SIZE
                    && z >= lot.origin().getZ() && z < lot.origin().getZ() + PlotLayout.SIZE) return 100;
            }
        }
        return rooms.contains(BlockPos.asLong(x, y, z)) ? 50 : 0;
    }
}
