package dev.livingvillages.navigation;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/// Откладывает цели одного вида на 200 игровых тиков.
/// @param data данные задачи, в которых сохраняются сроки
/// @param key ключ группы целей
/// @param now текущий игровой тик
public record RouteCooldown(CompoundTag data, String key, long now) {
    /// Возвращает истину, если к указанной цели снова можно идти.
    /// @param pos Цель в блоках мира.
    /// @return true после истечения задержки для этой цели.
    public boolean allows(BlockPos pos) {
        return data.getCompoundOrEmpty(key).getLongOr(Long.toString(pos.asLong()), 0) <= now;
    }

    /// Откладывает указанную цель и удаляет истёкшие сроки из группы.
    /// @param pos Цель, которую требуется отложить.
    public void defer(BlockPos pos) {
        var deadlines = data.getCompoundOrEmpty(key);
        for (String id : List.copyOf(deadlines.keySet())) {
            if (deadlines.getLongOr(id, 0) <= now) deadlines.remove(id);
        }
        deadlines.putLong(Long.toString(pos.asLong()), now + 200);
        data.put(key, deadlines);
    }
}
