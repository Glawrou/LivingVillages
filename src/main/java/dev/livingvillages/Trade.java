package dev.livingvillages;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Описывает рабочее место, инструмент и каталог домов профессии. */
enum Trade {
    MINER("miner", "furnace", Items.WOODEN_PICKAXE, Blocks.FURNACE, 18, 5),
    WHEAT_FARMER("wheat_farmer", "field_composter", Items.WOODEN_HOE, Blocks.COMPOSTER, 9, 6);

    private final String id;
    private final String workSiteId;
    private final Item tool;
    private final Block templateStation;
    private final int width;
    private final int lastLevel;

    Trade(String id, String workSiteId, Item tool, Block templateStation, int width, int lastLevel) {
        this.id = id;
        this.workSiteId = workSiteId;
        this.tool = tool;
        this.templateStation = templateStation;
        this.width = width;
        this.lastLevel = lastLevel;
    }

    String id() { return id; }
    String workSiteId() { return workSiteId; }
    Item tool() { return tool; }
    Block templateStation() { return templateStation; }
    Block station() { return this == WHEAT_FARMER ? LivingVillages.fieldComposter() : templateStation; }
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

    int previous(int current) { return this == MINER && current == 5 ? 3 : current - 1; }
}
