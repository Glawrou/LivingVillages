package dev.livingvillages.village;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.site.TerrainSurface;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/// Сравнивает сухие площадки в кольце вокруг первого участка без генерации чанков.
final class VillageCenter {
    static BlockPos choose(ServerLevel level, BlockPos origin) {
        var house = PopulationDensity.midpoint(origin);
        BlockPos best = null;
        int highest = Integer.MIN_VALUE;
        for (int dx = -64; dx <= 64; dx += 4) {
            for (int dz = -64; dz <= 64; dz += 4) {
                int squared = dx * dx + dz * dz;
                if (squared < 48 * 48 || squared > 64 * 64) continue;
                var point = house.offset(dx, 0, dz);
                if (!new PopulationDensity(point).outskirts(house)) continue;
                if (best == null) best = point;
                if (!level.isLoaded(point)) continue;
                var ground = TerrainSurface.above(level, point.getX(), point.getZ());
                int score = (Access.stand(level, ground) ? 2000 : 0)
                    + flatness(level, ground) * 100 - Math.abs(ground.getY() - house.getY())
                    - Math.abs((point.getX() & 15) - 8) - Math.abs((point.getZ() & 15) - 8);
                if (score > highest) {
                    highest = score;
                    best = ground;
                }
            }
        }
        return best;
    }

    private static int flatness(ServerLevel level, BlockPos center) {
        int score = 0;
        for (int x = -4; x <= 4; x += 4) {
            for (int z = -4; z <= 4; z += 4) {
                var pos = center.offset(x, 0, z);
                if (level.isLoaded(pos) && Access.stand(level, pos)) score++;
            }
        }
        return score;
    }
}
