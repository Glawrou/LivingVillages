package dev.livingvillages;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Описывает рабочее место, инструмент и каталог домов профессии. */
enum Trade {
    MINER("miner", Items.WOODEN_PICKAXE, Blocks.FURNACE, 18, 5),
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

    String id() { return id; }
    Item tool() { return tool; }
    Block legacyStation() { return legacyStation; }

    Block station() {
        var stations = LivingVillages.WORKSTATIONS;
        return this == MINER ? stations.miner.get() : stations.wheat.get();
    }

    boolean matchesStation(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(station()) || state.is(legacyStation);
    }

    int width() { return width; }

    static Trade of(net.minecraft.nbt.CompoundTag data) {
        String key = data.getStringOr("trade", "");
        for (var trade : values()) if (trade.id.equals(key)) return trade;
        return null;
    }

    int next(int current) {
        if (current >= lastLevel) return 0;
        if (this == MINER && current == 3) return 5;
        return current + 1;
    }

}
