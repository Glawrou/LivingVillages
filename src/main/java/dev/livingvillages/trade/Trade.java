package dev.livingvillages.trade;

import dev.livingvillages.LivingVillages;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/// Описывает рабочее место, инструмент и каталог домов профессии.
public enum Trade {
    /// Шахтёр.
    MINER("miner", Items.WOODEN_PICKAXE, Blocks.FURNACE, 18, 5),
    /// Пшеничник.
    WHEAT_FARMER("wheat_farmer", Items.WOODEN_HOE, Blocks.COMPOSTER, 9, 6);

    private final String id;
    private final Item tool;
    private final Block legacyStation;
    private final int width;
    private final int lastLevel;

    Trade(String id, Item tool, Block station, int width, int lastLevel) {
        this.id = id;
        this.tool = tool;
        this.legacyStation = station;
        this.width = width;
        this.lastLevel = lastLevel;
    }

    /// Возвращает стабильный идентификатор профессии для сохранения.
    /// @return Идентификатор профессии.
    public String id() { return id; }
    /// Возвращает базовый инструмент профессии.
    /// @return Предмет основного инструмента.
    public Item tool() { return tool; }
    /// Возвращает рабочий блок профессии из старых сохранений.
    /// @return Блок прежней станции.
    public Block legacyStation() { return legacyStation; }

    /// Возвращает зарегистрированный рабочий блок профессии.
    /// @return Блок станции.
    public Block station() {
        var stations = LivingVillages.workstations();
        return this == MINER ? stations.miner() : stations.wheat();
    }

    boolean matchesStation(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(station()) || state.is(legacyStation);
    }

    /// Определяет размер зоны проекта дома профессии.
    /// @return Длина стороны дома в блоках.
    public int width() { return width; }

    /// Читает профессию из сохранённого состояния.
    /// @param data Сохраняемое состояние жителя.
    /// @return Профессия или null при отсутствии известной записи.
    public static Trade of(net.minecraft.nbt.CompoundTag data) {
        String key = data.getStringOr("trade", "");
        for (var trade : values()) if (trade.id.equals(key)) return trade;
        return null;
    }

    /// Определяет следующий уровень развития для профессии.
    /// @param current Текущий уровень развития дома.
    /// @return Следующий уровень или 0, если дальнейшего улучшения нет.
    public int next(int current) {
        if (current >= lastLevel) return 0;
        if (this == MINER && current == 3) return 5;
        return current + 1;
    }

}
