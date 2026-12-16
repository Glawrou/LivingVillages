package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.SaplingBlock;

import java.util.Arrays;

/** Сохраняет координаты посадок и бюджет случайных тактов отдельно для каждой позиции. */
final class Seedlings {
    private static final long VOLUME = 4096;
    private static final long LIMIT = VOLUME * 128;

    private static CompoundTag tracked(CompoundTag data) {
        CompoundTag seeds = data.getCompoundOrEmpty("seeds");
        if (!data.contains("seeds")) data.put("seeds", seeds);
        if (data.contains("sapling")) {
            long pos = data.getLongOr("sapling", 0);
            seeds.putLong(Long.toString(pos), VOLUME * data.getIntOr("growth", 0));
            data.remove("sapling");
            data.remove("growth");
        }
        return seeds;
    }

    static void plant(CompoundTag data, BlockPos pos) {
        CompoundTag seeds = tracked(data);
        // При повторной посадке не применять время, накопленное прежним деревом.
        seeds.putLong(Long.toString(pos.asLong()), 0);
    }

    static void accrue(CompoundTag data, long elapsed, int randomTicks) {
        if (randomTicks <= 0 || elapsed <= 0) return;
        CompoundTag seeds = tracked(data);
        for (String key : seeds.keySet()) {
            long attempts = seeds.getLongOr(key, 0) + elapsed * randomTicks;
            seeds.putLong(key, Math.min(LIMIT, attempts));
        }
        queue(data, seeds);
    }

    private static void queue(CompoundTag data, CompoundTag seeds) {
        long[] ready = seeds.keySet().stream().filter(key -> seeds.getLongOr(key, 0) >= VOLUME)
            .mapToLong(Long::parseLong).sorted().toArray();
        if (ready.length == 0) data.remove("growthQueue");
        else data.putLongArray("growthQueue", ready);
        data.putInt("growthIndex", 0);
    }

    static void step(ServerLevel level, CompoundTag data, Territory area) {
        if (!data.contains("growthQueue")) return;
        long[] queue = data.getLongArray("growthQueue").orElseThrow();
        int index = data.getIntOr("growthIndex", 0);
        long raw = queue[index];
        BlockPos pos = BlockPos.of(raw);
        CompoundTag seeds = tracked(data);
        String key = Long.toString(raw);
        long remaining = seeds.getLongOr(key, 0);
        if (remaining >= VOLUME && area.contains(pos) && !Plots.of(level).protectedAt(pos)) {
            var state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof SaplingBlock)
                || !state.is(new Wood(data.getStringOr("wood", "oak")).seed())) {
                seeds.remove(key);
            } else if (Territory.around(pos).loaded(level)) {
                seeds.putLong(key, remaining - VOLUME);
                state.randomTick(level, pos, level.getRandom());
            } else {
                // Сохранить бюджет на следующую загрузку, не ждать соседний чанк в цикле.
                queue[index] = Long.MIN_VALUE;
                data.putLongArray("growthQueue", queue);
            }
        } else if (remaining >= VOLUME) seeds.remove(key);
        if (++index < queue.length) {
            data.putInt("growthIndex", index);
            return;
        }
        long[] next = Arrays.stream(queue).filter(p -> p != Long.MIN_VALUE
            && seeds.getLongOr(Long.toString(p), 0) >= VOLUME).toArray();
        if (next.length == 0) data.remove("growthQueue");
        else data.putLongArray("growthQueue", next);
        data.putInt("growthIndex", 0);
    }
}
