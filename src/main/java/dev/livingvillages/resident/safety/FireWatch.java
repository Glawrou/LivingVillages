package dev.livingvillages.resident.safety;

import dev.livingvillages.site.Territory;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.chunk.LevelChunk;

/// Делит результаты поиска огня между работниками, не удерживая выгруженные чанки.
public final class FireWatch {
    private record Scan(long time, List<BlockPos> fires) {}
    private final WeakHashMap<LevelChunk, Scan> cache = new WeakHashMap<>();

    BlockPos nearest(ServerLevel level, Territory area, BlockPos center, List<Long> skipped) {
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        for (int x = area.x(); x < area.x() + 48; x += 16) {
            for (int z = area.z(); z < area.z() + 48; z += 16) {
                var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (chunk == null) continue;
                var scan = cache.get(chunk);
                if (scan == null || level.getGameTime() - scan.time() >= 20) {
                    scan = scan(level, chunk, x, z);
                    cache.put(chunk, scan);
                }
                for (var pos : scan.fires()) {
                    double d = pos.distSqr(center);
                    if (d >= distance || skipped.contains(pos.asLong()) || !level.getBlockState(pos).is(BlockTags.FIRE)) continue;
                    distance = d;
                    best = pos;
                }
            }
        }
        return best;
    }

    private Scan scan(ServerLevel level, LevelChunk chunk, int x, int z) {
        var fires = new ArrayList<BlockPos>();
        for (int i = 0; i < chunk.getSections().length; i++) {
            var section = chunk.getSection(i);
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(BlockTags.FIRE))) continue;
            int bottom = level.getSectionYFromSectionIndex(i) << 4;
            for (int n = 0; n < 4096; n++) {
                int dx = n & 15, dy = n >> 8, dz = (n >> 4) & 15;
                if (section.getBlockState(dx, dy, dz).is(BlockTags.FIRE))
                    fires.add(new BlockPos(x + dx, bottom + dy, z + dz));
            }
        }
        return new Scan(level.getGameTime(), fires);
    }
}
