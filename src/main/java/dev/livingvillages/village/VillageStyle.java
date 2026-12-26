package dev.livingvillages.village;

import static net.minecraft.world.item.DyeColor.*;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;

/// Предпочтения биома при основании деревни. Готовое знамя не зависит от будущих изменений палитры.
public enum VillageStyle {
    /// Стиль равнин.
    PLAINS(List.of(GREEN, YELLOW, LIME), "flower", "rhombus", "small_stripes"),
    /// Стиль леса.
    FOREST(List.of(GREEN, BROWN), "triangles_bottom", "rhombus", "cross"),
    /// Стиль березняка.
    BIRCH(List.of(WHITE, GREEN), "small_stripes", "flower"),
    /// Стиль тайги.
    TAIGA(List.of(GREEN, BLUE, BROWN), "triangles_bottom", "diagonal_left"),
    /// Стиль снежных биомов.
    SNOW(List.of(WHITE, LIGHT_BLUE, BLUE), "cross", "rhombus"),
    /// Стиль пустыни.
    DESERT(List.of(YELLOW, ORANGE), "circle", "triangles_bottom", "rhombus"),
    /// Стиль саванны.
    SAVANNA(List.of(ORANGE, RED, YELLOW), "circle", "diagonal_left"),
    /// Стиль джунглей.
    JUNGLE(List.of(LIME, GREEN, YELLOW), "flower", "small_stripes"),
    /// Стиль болот.
    SWAMP(List.of(GREEN, BROWN, PURPLE), "curly_border", "circle"),
    /// Стиль гор.
    MOUNTAIN(List.of(GRAY, WHITE, BLUE), "triangles_bottom", "cross"),
    /// Стиль вишнёвой рощи.
    CHERRY(List.of(PINK, WHITE, MAGENTA), "flower", "circle", "rhombus"),
    /// Стиль пустошей.
    BADLANDS(List.of(RED, ORANGE, BROWN), "diagonal_left", "stripe_middle");

    private final List<DyeColor> colors;
    private final List<String> patterns;

    VillageStyle(List<DyeColor> colors, String... patterns) {
        this.colors = colors;
        this.patterns = List.of(patterns);
    }

    static VillageStyle of(String biome) {
        if (biome.contains("snow") || biome.contains("frozen") || biome.contains("ice_spikes")
            || biome.equals("minecraft:grove")) return SNOW;
        if (biome.contains("cherry")) return CHERRY;
        if (biome.contains("birch")) return BIRCH;
        if (biome.contains("savanna")) return SAVANNA;
        if (biome.contains("badlands")) return BADLANDS;
        if (biome.contains("desert")) return DESERT;
        if (biome.contains("swamp")) return SWAMP;
        if (biome.contains("jungle")) return JUNGLE;
        if (biome.contains("taiga")) return TAIGA;
        if (biome.contains("peak") || biome.contains("windswept") || biome.contains("mountain")) return MOUNTAIN;
        if (biome.contains("forest") || biome.contains("pale_garden")) return FOREST;
        return PLAINS;
    }

    CompoundTag generate(RandomSource random, List<String> available) {
        var flag = new CompoundTag();
        flag.putString("name", "livingvillages.village." + name().toLowerCase(Locale.ROOT) + "." + random.nextInt(2));
        var base = choose(random, colors, Arrays.asList(DyeColor.values()));
        flag.putString("base", base.getName());
        flag.putString("ink", opposite(base).getName());
        int count = 1 + random.nextInt(3);
        flag.putInt("layers", count);
        for (int i = 0; i < count; i++) flag.putString("layer" + i, choose(random, patterns, available));
        return flag;
    }

    /// Собирает слои узора флага из сохранённых данных и реестров Minecraft.
    /// @param registries Доступ к реестрам узоров и цветов Minecraft.
    /// @param flag Сохранённые характеристики флага.
    /// @return Слои узора для блока знамени.
    public static net.minecraft.world.level.block.entity.BannerPatternLayers bannerPatterns(
            net.minecraft.core.HolderLookup.Provider registries, CompoundTag flag) {
        var registry = registries.lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN);
        var layers = new net.minecraft.world.level.block.entity.BannerPatternLayers.Builder();
        var ink = DyeColor.byName(flag.getStringOr("ink", ""), BLACK);
        for (int i = 0; i < flag.getIntOr("layers", 0); i++) {
            var pattern = net.minecraft.resources.Identifier.parse("minecraft:" + flag.getStringOr("layer" + i, "cross"));
            layers.addIfRegistered(registry,
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BANNER_PATTERN, pattern), ink);
        }
        return layers.build();
    }

    private static <T> T choose(RandomSource random, List<T> preferred, List<T> all) {
        var pool = random.nextInt(5) == 0 ? all.stream().filter(p -> !preferred.contains(p)).toList() : preferred;
        if (pool.isEmpty()) pool = preferred;
        return pool.get(random.nextInt(pool.size()));
    }

    private static float hue(DyeColor dye) {
        int rgb = dye.getTextureDiffuseColor();
        return Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null)[0];
    }

    private static DyeColor opposite(DyeColor base) {
        return switch (base) {
            case WHITE, LIGHT_GRAY -> BLACK;
            case BLACK, GRAY -> WHITE;
            default -> {
                float hue = hue(base);
                DyeColor best = base;
                float error = 1;
                for (var dye : DyeColor.values()) {
                    if (dye == WHITE || dye == LIGHT_GRAY || dye == BLACK || dye == GRAY) continue;
                    float delta = Math.abs(Math.abs(hue - hue(dye)) - 0.5f);
                    if (delta < error) {
                        best = dye;
                        error = delta;
                    }
                }
                yield best;
            }
        };
    }
}
