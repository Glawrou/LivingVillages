package dev.livingvillages;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

record Wood(String type) {
    static Wood of(net.minecraft.nbt.CompoundTag data) {
        return new Wood(data.getStringOr("wood", "oak"));
    }

    static String forBiome(String biome) {
        if (biome.contains("dark_forest")) return "dark_oak";
        if (biome.contains("pale_garden")) return "pale_oak";
        if (biome.contains("windswept_hills") || biome.contains("taiga") || biome.contains("grove") && !biome.contains("cherry")) return "spruce";
        for (String type : new String[]{"birch", "jungle", "mangrove", "cherry"}) {
            if (biome.contains(type)) return type;
        }
        return biome.contains("savanna") ? "acacia" : "oak";
    }

    int width() {
        return type.equals("dark_oak") || type.equals("pale_oak") ? 2 : 1;
    }

    Block block(String suffix) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(type + "_" + suffix));
    }

    Block strippedLog() {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("stripped_" + type + "_log"));
    }

    Block seed() {
        return block(type.equals("mangrove") ? "propagule" : "sapling");
    }
}
