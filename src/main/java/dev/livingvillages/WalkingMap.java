package dev.livingvillages;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Хранит поверхности, обследованные работниками измерения. Поиск пути и отладка только читают кеш. */
final class WalkingMap {
    private static final Map<ServerLevel, WalkingMap> ACTIVE = new WeakHashMap<>();
    private static final int LIMIT = 1024;
    private static final int HALF = 4;
    private static final int HEIGHT = 3;
    private static final int EMPTY = -1;
    private final Map<Long, Integer> zones = new HashMap<>();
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
        // Блок может быть опорой, занимать место ног или находиться на уровне головы.
        int x = pos.getX(), z = pos.getZ();
        for (int y = pos.getY() - 1; y <= pos.getY() + 1; y++) {
            var tile = map.tiles.get(key(x, y, z));
            int slot = index(x, y, z);
            if (tile == null || tile.cells[slot] == 0) continue;
            tile.cells[slot] = 0;
            tile.known[slot & 63] &= (byte)~(1 << (y & 7));
            tile.changed = ++map.edits;
            map.revision++;
        }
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
        if (moved || nearbyEdit) avoidFurniture(worker);
    }

    private void avoidFurniture(Villager worker) {
        var navigation = worker.getNavigation();
        var path = navigation.getPath();
        if (path == null || path.isDone()) return;
        int first = path.getNextNodeIndex();
        for (int i = first; i < Math.min(first + HALF, path.getNodeCount()); i++) {
            var node = path.getNode(i);
            if (node.costMalus < 8 && cell(node.x, node.y, node.z) >> 5 == 1) {
                navigation.recomputePath();
                return;
            }
        }
    }

    void add(PlotLayout lot) {
        for (int x = -3; x < PlotLayout.SIZE + 3; x++) {
            for (int z = -3; z < PlotLayout.SIZE + 3; z++) {
                var p = lot.at(x, 0, z);
                long key = p.atY(0).asLong();
                if (x >= 0 && x < PlotLayout.SIZE && z < 0) {
                    zones.put(key, 100);
                    continue;
                }
                int distance = Math.max(Math.max(-x, x - 8), Math.max(-z, z - 8));
                if (distance <= 0) continue;
                int score = 15 * (distance - 1);
                zones.merge(key, score, (old, value) -> old == 100 ? old : Math.min(old, value));
            }
        }
        revision++;
    }

    static boolean furniture(BlockState floor) {
        return floor.hasBlockEntity() || floor.is(BlockTags.BEDS) || floor.is(BlockTags.ANVIL)
            || floor.is(Blocks.CRAFTING_TABLE) || floor.is(Blocks.FLETCHING_TABLE)
            || floor.is(Blocks.CARTOGRAPHY_TABLE) || floor.is(Blocks.SMITHING_TABLE)
            || floor.is(Blocks.LOOM) || floor.is(Blocks.STONECUTTER) || floor.is(Blocks.GRINDSTONE);
    }

    // В младших пяти битах высота опоры в шестнадцатых блока, выше — тип поверхности.
    private static short measure(ServerLevel level, BlockPos feet) {
        var below = feet.below();
        var floor = level.getBlockState(below);
        var state = level.getBlockState(feet);
        boolean ladder = state.is(Blocks.LADDER);
        if (!ladder && floor.isAir()) return EMPTY;
        if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)
            || !ladder && !state.getCollisionShape(level, feet).isEmpty()) return EMPTY;
        var above = feet.above();
        var head = level.getBlockState(above);
        if (head.is(BlockTags.FIRE) || !head.getFluidState().isEmpty()
            || !head.is(Blocks.LADDER) && !head.getCollisionShape(level, above).isEmpty()) return EMPTY;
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
        int type = furniture ? 1 : road ? 4 : stairs ? 3 : 2;
        return (short)((type << 5) | height);
    }

    int cell(int x, int y, int z) {
        var tile = tiles.get(key(x, y, z));
        return tile == null ? 0 : tile.cells[index(x, y, z)];
    }

    int score(int x, int z, int cell) {
        if (cell <= 0) return 50;
        int zone = zones.getOrDefault(BlockPos.asLong(x, 0, z), 50);
        return switch (cell >> 5) {
            case 1 -> -1;
            case 3 -> Math.max(85, zone);
            case 4 -> 100;
            default -> zone;
        };
    }

    float cost(BlockPos feet) {
        int score = score(feet.getX(), feet.getZ(), cell(feet.getX(), feet.getY(), feet.getZ()));
        return score < 0 ? 8f : (100 - score) / 65f;
    }
}
