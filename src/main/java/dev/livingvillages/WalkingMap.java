package dev.livingvillages;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;

/** Хранит поверхности, обследованные работниками измерения. Поиск пути и отладка только читают кеш. */
final class WalkingMap {
    private static final Map<ServerLevel, WalkingMap> ACTIVE = new WeakHashMap<>();
    private static final int LIMIT = 1024;
    private static final int HALF = 4;
    private static final int HEIGHT = 3;
    private static final int EMPTY = -1;
    private final Long2ObjectOpenHashMap<List<Zone>> zones = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<Tile> tiles = new Long2ObjectLinkedOpenHashMap<>();
    private final Map<Villager, Window> observers = new WeakHashMap<>();
    private long revision;
    private long edits;

    // Куб 8 × 8 × 8 нужен только для хранения. Обход ограничен окном вокруг ног жителя.
    private static final class Tile {
        final short[] cells = new short[512];
        final byte[] known = new byte[64];
        long changed;
    }

    private record Window(BlockPos center, long version) {}

    static WalkingMap existing(ServerLevel level) { return ACTIVE.get(level); }

    long revision() { return revision; }

    private static long key(int x, int y, int z) {
        return BlockPos.asLong(x >> 3, y >> 3, z >> 3);
    }

    private static int index(int x, int y, int z) {
        return (x & 7) | ((z & 7) << 3) | ((y & 7) << 6);
    }

    static void invalidate(ServerLevel level, BlockPos pos) {
        var map = existing(level);
        if (map == null) return;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        map.clear(x, y + 1, z, false);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean neighbor = dx != 0 || dz != 0;
                map.clear(x + dx, y, z + dz, neighbor);
                map.clear(x + dx, y - 1, z + dz, neighbor);
            }
        }
    }

    private void clear(int x, int y, int z, boolean neighbor) {
        var tile = tiles.get(key(x, y, z));
        if (tile == null) return;
        int slot = index(x, y, z);
        short old = tile.cells[slot];
        if (old == 0 || neighbor && old == EMPTY) return;
        tile.cells[slot] = 0;
        tile.known[slot & 63] &= (byte)~(1 << (y & 7));
        tile.changed = ++edits;
        if (old != EMPTY) revision++;
    }

    void observe(ServerLevel level, Villager worker) {
        var center = worker.blockPosition();
        var previous = observers.get(worker);
        if (previous == null) ACTIVE.put(level, this);
        boolean moved = previous == null || !previous.center().equals(center);
        if (!moved && previous.version() == edits) return;
        int minX = center.getX() - HALF, minZ = center.getZ() - HALF, minY = center.getY() - HEIGHT;
        int maxX = minX + 7, maxZ = minZ + 7, maxY = center.getY() + HEIGHT;
        var cursor = new BlockPos.MutableBlockPos();
        boolean nearbyEdit = false;
        for (int x = minX & ~7; x <= maxX; x += 8) {
            for (int z = minZ & ~7; z <= maxZ; z += 8) {
                if (!level.hasChunkAt(x, z)) continue;
                for (int y = minY & ~7; y <= maxY; y += 8) {
                    long id = key(x, y, z);
                    var tile = tiles.getAndMoveToLast(id);
                    if (tile == null) {
                        if (tiles.size() >= LIMIT) {
                            tiles.removeFirst();
                            revision++;
                        }
                        tile = new Tile();
                        tiles.put(id, tile);
                    } else if (!moved && tile.changed <= previous.version()) continue;
                    if (!moved) nearbyEdit = true;
                    int low = Math.max(minY, y) - y, high = Math.min(maxY, y + 7) - y;
                    int mask = ((2 << high) - 1) & (-1 << low);
                    for (int i = Math.max(minX, x); i <= Math.min(maxX, x + 7); i++) {
                        for (int k = Math.max(minZ, z); k <= Math.min(maxZ, z + 7); k++) {
                            int column = index(i, 0, k);
                            int missing = mask & ~tile.known[column];
                            if (missing == 0) continue;
                            for (; missing != 0; missing &= missing - 1) {
                                int bit = Integer.numberOfTrailingZeros(missing);
                                short cell = measure(level, cursor.set(i, y + bit, k));
                                tile.cells[column | (bit << 6)] = cell;
                                if (cell != EMPTY) revision++;
                            }
                            tile.known[column] |= (byte)mask;
                        }
                    }
                }
            }
        }
        observers.put(worker, new Window(center.immutable(), edits));
        if (moved || nearbyEdit) avoidObstacles(worker);
    }

    private void avoidObstacles(Villager worker) {
        var navigation = worker.getNavigation();
        var path = navigation.getPath();
        if (path == null || path.isDone()) return;
        int first = path.getNextNodeIndex();
        for (int i = first; i < Math.min(first + HALF, path.getNodeCount()); i++) {
            var node = path.getNode(i);
            if (node.type == net.minecraft.world.level.pathfinder.PathType.WALKABLE
                && cost(node.asBlockPos()) > node.costMalus + .5f) {
                navigation.recomputePath();
                return;
            }
        }
    }

    // Индекс хранит границы участка и полосы дороги, без разметки отдельных клеток.
    private record Zone(int x, int z, int roadX, int roadZ, int endX, int endZ) {
        int preference(int px, int pz) {
            if (px >= roadX && px <= endX && pz >= roadZ && pz <= endZ) return 100;
            return 50;
        }
    }

    void add(PlotLayout lot) {
        var start = lot.at(0, 0, -PlotLayout.CELL);
        var end = lot.at(PlotLayout.SIZE - 1, 0, -1);
        var center = lot.at(PlotLayout.CENTER, 0, PlotLayout.CENTER);
        var zone = new Zone(center.getX(), center.getZ(), Math.min(start.getX(), end.getX()),
            Math.min(start.getZ(), end.getZ()), Math.max(start.getX(), end.getX()), Math.max(start.getZ(), end.getZ()));
        int radius = PlotLayout.CENTER + 3;
        for (int x = (center.getX() - radius) & ~7; x <= center.getX() + radius; x += 8) {
            for (int z = (center.getZ() - radius) & ~7; z <= center.getZ() + radius; z += 8) {
                long id = key(x, 0, z);
                var nearby = zones.get(id);
                if (nearby == null) {
                    nearby = new ArrayList<>();
                    zones.put(id, nearby);
                }
                nearby.add(zone);
            }
        }
        revision++;
    }

    private int zoneScore(int x, int z) {
        var nearby = zones.get(key(x, 0, z));
        if (nearby == null) return 50;
        int score = 50;
        for (int i = 0; i < nearby.size(); i++) {
            int local = nearby.get(i).preference(x, z);
            if (local == 100) return 100;
            score = Math.min(score, local);
        }
        return score;
    }

    static boolean furniture(BlockState floor) {
        return floor.hasBlockEntity() || floor.is(BlockTags.BEDS) || floor.is(BlockTags.ANVIL)
            || floor.is(Blocks.CRAFTING_TABLE) || floor.is(Blocks.FLETCHING_TABLE)
            || floor.is(Blocks.CARTOGRAPHY_TABLE) || floor.is(Blocks.SMITHING_TABLE)
            || floor.is(Blocks.LOOM) || floor.is(Blocks.STONECUTTER) || floor.is(Blocks.GRINDSTONE);
    }

    private static boolean obstruction(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.isAir() || state.is(BlockTags.STAIRS) || state.getBlock() instanceof DoorBlock
            || state.is(Blocks.LADDER)) return false;
        var shape = state.getCollisionShape(level, pos);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) >= .9;
    }

    private static int surroundings(ServerLevel level, BlockPos feet) {
        boolean obstacle = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                var p = feet.offset(dx, 0, dz);
                if (!level.isLoaded(p)) continue;
                var state = level.getBlockState(p);
                if (state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()
                    && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    && (state.getValue(DoorBlock.FACING).getAxis() == Direction.Axis.X ? dz == 0 : dx == 0)) return 4;
                if (!obstacle && obstruction(level, p) && obstruction(level, p.above())) obstacle = true;
            }
        }
        return obstacle ? 5 : 2;
    }

    // В младших пяти битах высота опоры в шестнадцатых блока, выше — тип поверхности.
    private static short measure(ServerLevel level, BlockPos feet) {
        var below = feet.below();
        var floor = level.getBlockState(below);
        var state = level.getBlockState(feet);
        boolean ladder = state.is(Blocks.LADDER);
        boolean doorway = state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()
            && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        if (!ladder && floor.isAir()) return EMPTY;
        if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)
            || !doorway && !ladder && !state.getCollisionShape(level, feet).isEmpty()) return EMPTY;
        var above = feet.above();
        var head = level.getBlockState(above);
        if (head.is(BlockTags.FIRE) || !head.getFluidState().isEmpty()
            || !(doorway && head.is(state.getBlock())) && !head.is(Blocks.LADDER) && !head.getCollisionShape(level, above).isEmpty()) return EMPTY;
        if (ladder) return (3 << 5) | 16;
        boolean furniture = furniture(floor);
        boolean stairs = floor.is(BlockTags.STAIRS);
        boolean road = floor.is(Blocks.DIRT_PATH);
        if (!furniture && !stairs && !road && !floor.is(BlockTags.SLABS)
            && !floor.isFaceSturdy(level, below, Direction.UP)) return EMPTY;
        var shape = floor.getCollisionShape(level, below);
        if (shape.isEmpty()) return EMPTY;
        int height = (int)Math.round(16 * shape.max(Direction.Axis.Y));
        if (height <= 0 || height > 16) return EMPTY;
        int type = furniture ? 1 : road || doorway || stairs ? 4 : surroundings(level, feet);
        return (short)((type << 5) | height);
    }

    int cell(int x, int y, int z) {
        var tile = tiles.get(key(x, y, z));
        return tile == null ? 0 : tile.cells[index(x, y, z)];
    }

    int score(int x, int z, int cell) {
        if (cell <= 0) return 50;
        int zone = zoneScore(x, z);
        return switch (cell >> 5) {
            case 1 -> -1;
            case 3 -> Math.max(85, zone);
            case 4 -> 100;
            case 5 -> zone == 100 ? 100 : 0;
            default -> zone;
        };
    }

    float cost(BlockPos feet) {
        int score = score(feet.getX(), feet.getZ(), cell(feet.getX(), feet.getY(), feet.getZ()));
        return score < 0 ? 8f : (100 - score) / 65f;
    }
}
