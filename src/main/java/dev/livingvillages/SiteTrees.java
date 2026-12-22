package dev.livingvillages;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;

/** Ищет естественные стволы на площадке и прослеживает нависшее бревно до его корня. */
final class SiteTrees {
    private static final int MARGIN = 5;

    record Bounds(int minX, int minZ, int maxX, int maxZ) {
        static Bounds of(PlotLayout lot) {
            return new Bounds(lot.minX(), lot.minZ(), lot.maxX(), lot.maxZ());
        }

        static Bounds square(BlockPos origin, int width) {
            return new Bounds(origin.getX(), origin.getZ(), origin.getX() + width - 1, origin.getZ() + width - 1);
        }

        Bounds expand(int margin) {
            return new Bounds(minX - margin, minZ - margin, maxX + margin, maxZ + margin);
        }

        boolean contains(BlockPos pos) {
            return pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ;
        }
    }

    static java.util.List<BlockPos> roots(ServerLevel level, Bounds bounds, BlockPos center, UUID owner) {
        var result = new java.util.ArrayList<BlockPos>();
        var plots = Plots.of(level);
        var search = bounds.expand(MARGIN);
        for (int z = search.minZ; z <= search.maxZ; z++) {
            for (int x = search.minX; x <= search.maxX; x++) {
                var column = new BlockPos(x, center.getY(), z);
                if (!level.isLoaded(column) || !plots.allowsHarvest(column, owner)) continue;
                var ground = Groundwork.ground(level, column, center);
                if (TreeSurvey.standingTree(level, ground)) result.add(ground);
            }
        }
        return result;
    }

    static boolean clearableLog(ServerLevel level, BlockPos pos, Territory area, Bounds bounds, UUID owner) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS)
            || !Plots.of(level).allowsHarvest(pos, owner)) return false;
        var root = trace(level, owner, area, pos, new HashSet<>(), bounds.expand(MARGIN));
        return root != null;
    }

    static BlockPos rootAt(ServerLevel level, BlockPos pos, Territory area, UUID owner) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS)
            || !Plots.of(level).allowsHarvest(pos, owner)) return null;
        return trace(level, owner, area, pos, new HashSet<>(), Bounds.square(pos.offset(-9, 0, -9), 19));
    }

    static boolean queueNearest(Villager worker, ServerLevel level, CompoundTag data, PlotLayout lot) {
        var bounds = Bounds.of(lot);
        var roots = roots(level, bounds, lot.origin(), worker.getUUID());
        if (!roots.isEmpty()) {
            PlotClearing.queue(data, lot, Wood.of(data), roots.stream().mapToLong(BlockPos::asLong).toArray());
            return true;
        }
        var search = bounds.expand(MARGIN);
        var checked = new HashSet<BlockPos>();
        for (var part : Blueprint.series(data).at(1).footprint()) {
            var pos = lot.origin().offset(part.offset());
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS) || checked.contains(pos)) continue;
            var root = trace(level, worker.getUUID(), Territory.around(lot.origin()), pos, checked, search);
            if (root != null) {
                var job = PlotClearing.queue(data, lot, Wood.of(data), new long[]{root.asLong()});
                job.putLong("branch", pos.asLong());
                return true;
            }
            if (checked.size() >= 384) break;
        }
        return false;
    }

    private static BlockPos trace(ServerLevel level, UUID owner, Territory area, BlockPos start,
                                  HashSet<BlockPos> checked, Bounds bounds) {
        var trunk = level.getBlockState(start).getBlock();
        var plots = Plots.of(level);
        var pending = new ArrayDeque<BlockPos>();
        pending.add(start);
        checked.add(start);
        while (!pending.isEmpty() && checked.size() < 384) {
            var log = pending.removeFirst();
            if (bounds.contains(log) && TreeSurvey.standingTree(level, log)) return log;
            for (var p : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 0, 1))) {
                if (!area.contains(p) || checked.contains(p) || !level.isLoaded(p)
                    || !level.getBlockState(p).is(trunk) || !plots.allowsHarvest(p, owner)) continue;
                var next = p.immutable();
                checked.add(next);
                pending.add(next);
            }
        }
        return null;
    }
}
