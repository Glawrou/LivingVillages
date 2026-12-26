package dev.livingvillages.construction;

import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/// Управляет временными сундуками по краям участка на время перестройки.
public final class TemporaryStorage {
    private static final int LIMIT = 20;
    private final PersonalStorage storage;
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos plot;

    /// Связывает временные сундуки строительного проекта с его хозяином.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public TemporaryStorage(Villager worker, ServerLevel level, CompoundTag data) {
        this.worker = worker;
        storage = new PersonalStorage(level, worker);
        this.level = level;
        this.data = data;
        plot = BlockPos.of(data.getLongOr("plot", 0));
    }

    /// Читает позицию временного сундука по индексу.
    /// @param data Сохраняемое состояние жителя.
    /// @param index Индекс временного сундука.
    /// @return Позиция временного сундука в мире.
    public static BlockPos position(CompoundTag data, int index) {
        return PlotLayout.of(data).at(index % 5 * 2, index / 10 * 2, 9 + index / 5 % 2 * 2);
    }

    /// Считает временные сундуки проекта.
    /// @param data Сохраняемое состояние жителя.
    /// @return Количество временных сундуков.
    public static int count(CompoundTag data) {
        return Math.clamp(data.getIntOr("boxes", data.contains("moving") ? 2 : 0), 0, LIMIT);
    }

    /// Рассчитывает число временных сундуков для переноса запасов и материалов.
    /// @param chest Сундук или его инвентарь.
    /// @param previous Прежний чертёж или состояние блока перед изменением.
    /// @return Требуемое количество временных сундуков.
    public static int required(Container chest, Blueprint previous) {
        int slots = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) if (!chest.getItem(i).isEmpty()) slots++;
        for (var entry : previous.bill().entrySet()) {
            int max = new ItemStack(entry.getKey()).getMaxStackSize();
            slots += Math.ceilDiv(entry.getValue(), max);
        }
        return Math.max(2 * Math.ceilDiv(chest.getContainerSize(), 27), Math.ceilDiv(slots, 27));
    }

    private ChestBlockEntity box(int index) {
        return storage.at(position(data, index));
    }

    /// Собирает доступные временные сундуки в один контейнер.
    /// @return Объединённый инвентарь или null.
    public Container contents() {
        Container result = null;
        for (int i = 0; i < count(data); i++) {
            var current = box(i);
            if (current == null) return null;
            result = result == null ? current : new CompoundContainer(result, current);
        }
        return result;
    }

    boolean create(int amount, Stock stock) {
        int first = count(data);
        if (first + amount > LIMIT || !Plots.of(level).owns(worker.getUUID(), plot)) return false;
        for (int i = first; i < first + amount; i++) {
            var pos = position(data, i);
            if (!level.isLoaded(pos) || !TerrainSurface.replaceable(level, pos)) return false;
        }
        stock.commit();
        data.putInt("boxes", first);
        data.putInt("temporaryLeft", amount);
        return true;
    }

    void placeNext(long ticks) {
        int index = count(data);
        if (!Plots.of(level).owns(worker.getUUID(), plot) || index >= LIMIT) return;
        var pos = position(data, index);
        if (!BlockPlacement.station(worker, data, pos, Blocks.CHEST.defaultBlockState(), ticks)) return;
        data.putInt("boxes", index + 1);
        int remaining = data.getIntOr("temporaryLeft", 1) - 1;
        if (remaining == 0) data.remove("temporaryLeft");
        else data.putInt("temporaryLeft", remaining);
    }

    void expand(Container all, Wood wood, Blueprint next, long ticks) {
        var planks = wood.block("planks");
        int spare = all.countItem(planks.asItem())
            - Upgrade.between(Blueprint.current(data), next).needed().getOrDefault(planks.asItem(), 0);
        var stock = new Stock(all);
        int needed = next.chests().size() - Blueprint.current(data).chests().size();
        if (all.countItem(Blocks.CHEST.asItem()) <= needed || !stock.take(Blocks.CHEST, 1)) {
            if (spare < 8 || !stock.take(planks, 8)) {
                data.putString("blocked", "storage_materials");
                return;
            }
        }
        if (!Access.beside(worker, data, BlockPos.of(data.getLongOr("bench", PlotLayout.of(data).bench().asLong())),
            Territory.around(plot))) return;
        long time = Math.min(Recipe.DURATION, data.getLongOr("expand", 0) + ticks);
        data.putLong("expand", time);
        if (time < Recipe.DURATION) return;
        if (create(1, stock)) {
            data.remove("blocked");
            data.remove("expand");
        } else data.putString("blocked", "storage_space");
    }

    /// Возвращает предметы с временного склада на рабочий склад.
    /// @param chest Сундук или его инвентарь.
    /// @param temporary Временный контейнер, из которого возвращаются вещи.
    public void recover(Container chest, Container temporary) {
        if (!Stock.transfer(temporary, chest)) {
            data.putString("blocked", "return_full");
            return;
        }
        int index = count(data) - 1;
        var current = box(index);
        if (current == null || !current.isEmpty()) return;
        var stock = new Stock(chest);
        if (!stock.add(List.of(new ItemStack(Blocks.CHEST)))) {
            data.putString("blocked", "return_full");
            return;
        }
        if (!stock.commit(() -> current.isEmpty() && level.setBlockAndUpdate(position(data, index),
            Blocks.AIR.defaultBlockState()))) return;
        data.putInt("boxes", index);
        if (index == 0) {
            data.remove("boxes");
            data.remove("moving");
            data.remove("blocked");
        }
    }
}
