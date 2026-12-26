package dev.livingvillages.forestry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

/// Определяет семейство древесины для выбора блоков и рецептов.
/// @param type Идентификатор семейства, например oak.
public record Wood(String type) {
    /// Читает выбранную породу дерева из состояния хозяйства.
    /// @param data Сохраняемое состояние жителя.
    /// @return Описание древесины хозяйства.
    public static Wood of(net.minecraft.nbt.CompoundTag data) {
        return new Wood(data.getStringOr("wood", "oak"));
    }

    /// Выбирает породу дерева по биому рабочей зоны.
    /// @param biome Идентификатор биома.
    /// @return Идентификатор породы.
    public static String forBiome(String biome) {
        if (biome.contains("dark_forest")) return "dark_oak";
        if (biome.contains("pale_garden")) return "pale_oak";
        if (biome.contains("windswept_hills") || biome.contains("taiga") || biome.contains("grove") && !biome.contains("cherry")) return "spruce";
        for (String type : new String[]{"birch", "jungle", "mangrove", "cherry"}) {
            if (biome.contains(type)) return type;
        }
        return biome.contains("savanna") ? "acacia" : "oak";
    }

    /// Определяет размер основания саженцев выбранной породы.
    /// @return Длина стороны посадочного квадрата в блоках.
    public int width() {
        return type.equals("dark_oak") || type.equals("pale_oak") ? 2 : 1;
    }

    /// Ищет блок выбранного семейства древесины по суффиксу.
    /// @param suffix Суффикс блока, например planks.
    /// @return Блок древесины для указанного вида изделия.
    public Block block(String suffix) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(type + "_" + suffix));
    }

    /// Находит обтёсанное бревно выбранной породы.
    /// @return Блок обтёсанной древесины.
    public Block strippedLog() {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("stripped_" + type + "_log"));
    }

    /// Находит посадочный блок выбранной породы.
    /// @return Блок саженца или другого материала посадки.
    public Block seed() {
        return block(type.equals("mangrove") ? "propagule" : "sapling");
    }
}
