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
    static boolean queueNearest(Villager worker, ServerLevel level, CompoundTag data, PlotLayout lot) {
        BlockPos nearest = null;
        double distance = Double.MAX_VALUE;
        for (int x = 0; x < PlotLayout.SIZE; x++) {
            for (int z = -1; z < PlotLayout.SIZE + PlotLayout.CELL; z++) {
                var column = lot.at(x, 0, z);
                if (!level.isLoaded(column)) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    var pos = column.above(dy);
                    double d = pos.distToCenterSqr(worker.position());
                    if (d >= distance || !TreeSurvey.standingTree(level, pos)) continue;
                    nearest = pos;
                    distance = d;
                }
            }
        }
        if (nearest != null) {
            PlotClearing.queue(data, lot, Wood.of(data), new long[]{nearest.asLong()});
            return true;
        }
        var checked = new HashSet<BlockPos>();
        for (var part : Blueprint.series(data).at(1).footprint()) {
            var pos = lot.origin().offset(part.offset());
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS) || checked.contains(pos)) continue;
            var root = trace(level, worker.getUUID(), Territory.around(lot.origin()), pos, checked);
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
                                  HashSet<BlockPos> checked) {
        var trunk = level.getBlockState(start).getBlock();
        var plots = Plots.of(level);
        var pending = new ArrayDeque<BlockPos>();
        pending.add(start);
        checked.add(start);
        while (!pending.isEmpty() && checked.size() < 384) {
            var log = pending.removeFirst();
            if (TreeSurvey.standingTree(level, log)) return log;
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
