package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

/** Отдельно откладывает недоступные цели одного вида, сохраняя сроки в игровых тиках. */
record RouteCooldown(CompoundTag data, String key, long now) {
    boolean allows(BlockPos pos) {
        return data.getCompoundOrEmpty(key).getLongOr(Long.toString(pos.asLong()), 0) <= now;
    }

    void defer(BlockPos pos) {
        var deadlines = data.getCompoundOrEmpty(key);
        for (String id : List.copyOf(deadlines.keySet())) {
            if (deadlines.getLongOr(id, 0) <= now) deadlines.remove(id);
        }
        deadlines.putLong(Long.toString(pos.asLong()), now + 200);
        data.put(key, deadlines);
    }
}
