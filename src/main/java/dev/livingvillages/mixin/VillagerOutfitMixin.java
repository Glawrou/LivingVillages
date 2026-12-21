package dev.livingvillages.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Выбирает одежду профессии по сохранённому биомному типу жителя. */
@Mixin(VillagerProfessionLayer.class)
abstract class VillagerOutfitMixin {
    @Unique
    private static final String livingvillages$root = "livingvillages:textures/entity/villager/profession/";

    @Unique
    private static final Map<Identifier, Map<String, Identifier>> livingvillages$outfits = Stream.of("lumberjack", "miner")
        .collect(Collectors.toUnmodifiableMap(profession -> Identifier.parse(livingvillages$root + profession + ".png"),
            profession -> Stream.of("plains", "taiga", "snow", "desert", "savanna", "jungle", "swamp")
                .collect(Collectors.toUnmodifiableMap(type -> type,
                    type -> Identifier.parse(livingvillages$root + profession + "/" + type + ".png")))));

    @ModifyExpressionValue(method = "submit", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/renderer/entity/layers/VillagerProfessionLayer;getIdentifier(Ljava/lang/String;Lnet/minecraft/core/Holder;)Lnet/minecraft/resources/Identifier;"))
    private Identifier livingvillages$outfit(Identifier original, @Local(argsOnly = true) LivingEntityRenderState state) {
        var outfits = livingvillages$outfits.get(original);
        if (outfits == null || !(state instanceof VillagerRenderState villager)
            || villager.villagerData == null) return original;
        var type = villager.villagerData.type().unwrapKey().orElse(null);
        String name = type == null ? "plains" : type.identifier().getPath();
        return outfits.getOrDefault(name, outfits.get("plains"));
    }
}
