package dev.livingvillages.stock;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.village.Plots;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/// Проверяет владельца и доступность сундуков без загрузки чанков.
public final class PersonalStorage {
    private static final String OWNER = "livingvillages";
    private final ServerLevel level;
    private final String owner;
    private final Villager worker;

    /// Открывает доступ к сундукам, закреплённым за указанным жителем.
    /// @param level Серверное измерение.
    /// @param worker Житель, выполняющий действие.
    public PersonalStorage(ServerLevel level, Villager worker) {
        this.level = level;
        this.worker = worker;
        owner = worker.getStringUUID();
    }

    /// Открывает доступ к сундукам, закреплённым за указанным жителем.
    /// @param level Серверное измерение.
    /// @param owner Идентификатор владельца.
    public PersonalStorage(ServerLevel level, UUID owner) {
        this.level = level;
        worker = null;
        this.owner = owner.toString();
    }

    private static ChestBlockEntity owned(ServerLevel level, BlockPos pos, String owner) {
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ChestBlockEntity chest
            && owner.equals(chest.getPersistentData().getStringOr(OWNER, ""))) return chest;
        return null;
    }

    /// Читает идентификатор владельца сундука из мира.
    /// @param level Серверное измерение.
    /// @param pos Позиция блока в мире.
    /// @return Идентификатор владельца или null.
    public static UUID owner(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return null;
        String owner = chest.getPersistentData().getStringOr(OWNER, "");
        try {
            return owner.isEmpty() ? null : UUID.fromString(owner);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /// Проверяет сундук и его принадлежность этому владельцу.
    /// @param pos Позиция блока в мире.
    /// @return Блок-сущность доступного сундука или null.
    public ChestBlockEntity at(BlockPos pos) {
        // Метка блока хранит владельца участка для наследования и перестройки дома.
        if (worker != null && LivingVillages.archer(worker)) {
            var data = Worker.state(worker, level);
            if (!data.getBooleanOr("archerStores", false) || !HouseSites.stores(data).contains(pos)) return null;
            var builder = Plots.of(level).ownerAt(pos);
            return builder == null ? null : owned(level, pos, builder.toString());
        }
        return owned(level, pos, owner);
    }

    private static void assign(ChestBlockEntity chest, String owner) {
        chest.getPersistentData().putString(OWNER, owner);
        chest.setChanged();
    }

    /// Записывает владельца в данные сундука.
    /// @param pos Позиция блока в мире.
    public void mark(BlockPos pos) {
        assign((ChestBlockEntity)level.getBlockEntity(pos), owner);
    }

    /// Меняет записанного владельца при наследовании хранилища.
    /// @param level Серверное измерение.
    /// @param pos Позиция блока в мире.
    /// @param previous Идентификатор прежнего владельца.
    /// @param successor Идентификатор нового владельца.
    public static void inherit(ServerLevel level, BlockPos pos, String previous, String successor) {
        var chest = owned(level, pos, previous);
        if (chest != null) assign(chest, successor);
    }

    /// Положение предмета в личном хранилище жителя.
    /// @param chest Сундук, содержащий найденный предмет.
    /// @param index Индекс ячейки в сундуке.
    public record Slot(ChestBlockEntity chest, int index) {
        /// Возвращает положение сундука, в котором находится ячейка.
        /// @return Координаты сундука в мире.
        public BlockPos position() { return chest.getBlockPos(); }
        /// Извлекает один предмет из выбранной ячейки.
        /// @return Извлечённая стопка из одного предмета или пустая стопка.
        public ItemStack takeOne() { return chest.removeItem(index, 1); }
    }

    /// Ищет ячейку с указанным предметом в доступных сундуках.
    /// @param positions Позиции проверяемых или перенесённых сундуков.
    /// @param item Предмет, участвующий в операции.
    /// @return Найденная ячейка или null.
    public Slot find(Iterable<BlockPos> positions, Item item) {
        for (var pos : positions) {
            var chest = at(pos);
            if (chest == null) continue;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (chest.getItem(i).is(item)) return new Slot(chest, i);
            }
        }
        return null;
    }

    /// Проверяет, открыт ли доступный сундук в данный момент.
    /// @param pos Позиция блока в мире.
    /// @return true, если сундук используется.
    public boolean inUse(BlockPos pos) {
        if (!level.isLoaded(pos)) return true;
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity box)) return false;
        for (var player : level.players()) {
            if (player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu menu) {
                var open = menu.getContainer();
                if (open == box || open instanceof CompoundContainer pair && pair.contains(box)) return true;
            }
        }
        return false;
    }
}
