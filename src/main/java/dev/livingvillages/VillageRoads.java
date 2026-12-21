package dev.livingvillages;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Сохраняет коридоры дорог деревни и защищает их от застройки и посадок. */
final class VillageRoads {
    private static final int SIZE = PlotLayout.CELL;
    private final Long2IntOpenHashMap columns = new Long2IntOpenHashMap();
    private final HashMap<BlockPos, Long> attachmentRetries = new HashMap<>();
    private final IdentityHashMap<CompoundTag, RoadRoutes> graphs = new IdentityHashMap<>();

    void index(CompoundTag routes) {
        for (String key : routes.keySet()) {
            for (long sector : routes.getLongArray(key).orElseThrow()) index(BlockPos.of(sector), 1);
        }
    }

    private void index(BlockPos sector, int delta) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                long cell = BlockPos.asLong(sector.getX() + x, 0, sector.getZ() + z);
                if (columns.addTo(cell, delta) + delta <= 0) columns.remove(cell);
            }
        }
    }

    List<BlockPos> corners(CompoundTag village) {
        return graph(village).corners();
    }

    List<BlockPos> nearFirst(CompoundTag village, BlockPos point) {
        return graph(village).nearFirst(point);
    }

    private RoadRoutes graph(CompoundTag village) {
        return graphs.computeIfAbsent(village, tag -> new RoadRoutes(Arrays.stream(sectors(tag.getCompoundOrEmpty("roadSectors")))
            .mapToObj(BlockPos::of).sorted(Comparator.comparingLong(BlockPos::asLong)).toList()));
    }

    boolean frontage(CompoundTag village, BlockPos exit) {
        return graph(village).frontage(exit);
    }

    long[] path(CompoundTag village, BlockPos from, BlockPos to, Runnable changed) {
        var graph = graph(village);
        var start = graph.nearest(from);
        var end = graph.nearest(to);
        if (start == null || end == null || start.equals(end) || start.distSqr(from) > 20 * 20) return new long[0];
        if (end.distSqr(to) + 16 >= start.distSqr(to)) return new long[0];
        var stored = village.getCompoundOrEmpty("travelRoads");
        String key = start.asLong() + "/" + end.asLong();
        var baked = stored.getLongArray(key);
        if (baked.isPresent()) return baked.get();
        long[] path = graph.between(start, end);
        if (stored.size() >= 64) stored.remove(stored.keySet().iterator().next());
        stored.putLongArray(key, path);
        village.put("travelRoads", stored);
        changed.run();
        return path;
    }

    boolean plan(ServerLevel level, Plots plots, CompoundTag village, BlockPos entrance, BlockPos center) {
        var paths = RoadPlanner.network(level, plots, entrance, center, pos -> !near(pos, 0));
        if (paths.size() < 3) return false;
        save(village, "network", paths);
        return true;
    }

    boolean attach(ServerLevel level, Plots plots, CompoundTag village, TradePlots.Home house, BlockPos exit) {
        var origin = house.origin();
        long now = level.getGameTime();
        if (now < attachmentRetries.getOrDefault(origin, 0L)) return false;
        var roads = corners(village);
        if (roads.isEmpty()) return false;
        var route = RoadPlanner.connect(level, plots, house, exit, roads, pos -> !near(pos, 0));
        if (route.isEmpty()) {
            attachmentRetries.put(origin, now + 200);
            return false;
        }
        attachmentRetries.remove(origin);
        save(village, house.origin(), route);
        return true;
    }

    private void save(CompoundTag village, BlockPos house, List<BlockPos> path) {
        save(village, Long.toString(house.asLong()), path);
        village.getCompoundOrEmpty("roads").remove(Long.toString(house.asLong()));
    }

    private void save(CompoundTag village, String key, List<BlockPos> path) {
        var routes = village.getCompoundOrEmpty("roadSectors");
        routes.getLongArray(key).ifPresent(old -> {
            for (long sector : old) index(BlockPos.of(sector), -1);
        });
        routes.putLongArray(key, path.stream().mapToLong(BlockPos::asLong).toArray());
        village.put("roadSectors", routes);
        village.remove("travelRoads");
        graphs.remove(village);
        for (var corner : path) index(corner, 1);
    }

    static long[] sectors(CompoundTag routes) {
        return routes.keySet().stream()
            .flatMapToLong(key -> Arrays.stream(routes.getLongArray(key).orElseThrow())).distinct().toArray();
    }

    boolean intersects(int minX, int minZ, int maxX, int maxZ) {
        long area = (maxX - (long)minX + 1) * (maxZ - (long)minZ + 1);
        if (area <= columns.size()) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (columns.containsKey(BlockPos.asLong(x, 0, z))) return true;
                }
            }
            return false;
        }
        for (long cell : columns.keySet()) {
            var pos = BlockPos.of(cell);
            if (pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ) return true;
        }
        return false;
    }

    boolean near(BlockPos pos, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (columns.containsKey(BlockPos.asLong(pos.getX() + x, 0, pos.getZ() + z))) return true;
            }
        }
        return false;
    }
}
