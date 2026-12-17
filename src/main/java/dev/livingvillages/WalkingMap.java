package dev.livingvillages;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

/** Общая для измерения оценка поверхности под ногами жителя. Хранит только запрошенные клетки. */
final class WalkingMap {
    private record Cell(int score, long expires) {}
    private final Map<Long, Integer> zones = new HashMap<>();
    private final LinkedHashMap<Long, Cell> cache = new LinkedHashMap<>();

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
        cache.clear();
    }

    int score(ServerLevel level, BlockPos feet) {
        long key = feet.asLong(), now = level.getGameTime();
        var cell = cache.get(key);
        if (cell != null && cell.expires() > now) return cell.score();
        if (!level.isLoaded(feet)) return 50;
        var floor = level.getBlockState(feet.below());
        int value = zones.getOrDefault(feet.atY(0).asLong(), 50);
        if (floor.is(Blocks.DIRT_PATH)) value = 100;
        else if (floor.is(BlockTags.STAIRS) || level.getBlockState(feet).is(Blocks.LADDER)) value = Math.max(85, value);
        if (cache.size() >= 32768) cache.pollFirstEntry();
        cache.put(key, new Cell(value, now + 100));
        return value;
    }
}
