package dev.livingvillages.construction;

import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.stock.Stock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/// Ведёт разборку выбранного блока. Добыча зачисляется только после успешного изменения мира.
public final class BlockRemoval {
    /// Результат попытки убрать один блок.
    public enum Result {
        /// Блок снят.
        REMOVED,
        /// Добыча не помещается в контейнер.
        FULL,
        /// Блок остался на месте.
        UNCHANGED
    }

    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos pos;
    private final BlockState expected;

    /// Подготавливает действие снятия блока с проверкой ожидаемого состояния.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    /// @param expected Ожидаемое состояние снимаемого блока.
    public BlockRemoval(Villager worker, CompoundTag data, BlockPos pos, BlockState expected) {
        this.worker = worker;
        this.level = (ServerLevel)worker.level();
        this.data = data;
        this.pos = pos;
        this.expected = expected;
    }

    // Сохранённые таймеры работы измеряются в сотых долях тика.
    /// Добавляет прошедшее время к сохранённому таймеру снятия блока.
    /// @param timer Ключ таймера в состоянии работника.
    /// @param ticks Число игровых тактов, выделенных на работу.
    /// @param duration Порог времени в единицах таймера.
    /// @return true, если таймер достиг длительности работы.
    public boolean ready(String timer, long ticks, long duration) {
        WorkAction.look(worker, data, pos);
        long progress = Math.min(duration, data.getLongOr(timer, 0) + ticks);
        data.putLong(timer, progress);
        return progress >= duration;
    }

    /// Рассчитывает необходимый прогресс снятия блока с учётом инструмента.
    /// @param tool Используемый инструмент или пустая стопка.
    /// @return Порог прогресса в сотых долях рабочего такта.
    public long duration(ItemStack tool) {
        float speed = tool.isEmpty() ? 1 : tool.getDestroySpeed(expected);
        return (long)Math.ceil(30 * expected.getDestroySpeed(level, pos) / speed) * 100;
    }

    /// Убирает ожидаемый блок, если его добычу можно поместить в контейнер.
    /// @param destination Контейнер для выпавших предметов.
    /// @param flags Флаги обновления блока Minecraft.
    /// @return Результат снятия блока или отказ из-за полного контейнера или смены блока.
    public Result excavate(Container destination, int flags) {
        return collect(destination, Block.getDrops(expected, level, pos, null), flags);
    }

    // При тесном складе оставляем добычу у строителя, чтобы не замуровать её в стене подвала.
    /// Расчищает подвал, складывая добычу в контейнер или выбрасывая её у строителя.
    /// @param destination Контейнер для выпавших предметов.
    /// @param flags Флаги обновления блока Minecraft.
    /// @return Результат снятия блока.
    public Result clearBasement(Container destination, int flags) {
        var drops = Block.getDrops(expected, level, pos, null);
        var result = collect(destination, drops, flags);
        if (result != Result.FULL) return result;
        if (!remove(flags)) return Result.UNCHANGED;
        for (var stack : drops) Block.popResource(level, worker.blockPosition(), stack);
        return Result.REMOVED;
    }

    /// Переносит указанные предметы в контейнер только при успешном снятии блока.
    /// @param destination Контейнер для сохранения выпавших предметов.
    /// @param drops Предметы, которые требуется сохранить.
    /// @param flags Флаги обновления блока Minecraft.
    /// @return Результат снятия блока.
    public Result collect(Container destination, List<ItemStack> drops, int flags) {
        var stock = new Stock(destination);
        if (!stock.add(drops)) return Result.FULL;
        return stock.commit(() -> remove(flags)) ? Result.REMOVED : Result.UNCHANGED;
    }

    /// Удаляет блок, если он по-прежнему совпадает с ожидаемым состоянием.
    /// @param flags Флаги обновления блока Minecraft.
    /// @return true при успешном удалении.
    public boolean remove(int flags) {
        if (!level.isLoaded(pos) || level.getBlockState(pos) != expected
            || !level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags)) return false;
        WorkAction.broken(worker, data, pos, expected);
        return true;
    }
}
