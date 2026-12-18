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

/** Выбирает одежду лесоруба по сохранённому типу жителя, сохраняя остальные слои модели. */
@Mixin(VillagerProfessionLayer.class)
abstract class LumberjackOutfitMixin {
    @Unique
    private static final Identifier livingvillages$base =
        Identifier.parse("livingvillages:textures/entity/villager/profession/lumberjack.png");

    @Unique
    private static final Map<String, Identifier> livingvillages$outfits = java.util.stream.Stream
        .of("plains", "taiga", "snow", "desert", "savanna", "jungle", "swamp")
        .collect(java.util.stream.Collectors.toUnmodifiableMap(name -> name,
            name -> Identifier.parse("livingvillages:textures/entity/villager/profession/lumberjack/" + name + ".png")));

    @ModifyExpressionValue(method = "submit", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/renderer/entity/layers/VillagerProfessionLayer;getIdentifier(Ljava/lang/String;Lnet/minecraft/core/Holder;)Lnet/minecraft/resources/Identifier;"))
    private Identifier livingvillages$outfit(Identifier original, @Local(argsOnly = true) LivingEntityRenderState state) {
        if (!livingvillages$base.equals(original) || !(state instanceof VillagerRenderState villager)
            || villager.villagerData == null) return original;
        var type = villager.villagerData.type().unwrapKey().orElse(null);
        String name = type == null ? "plains" : type.identifier().getPath();
        return livingvillages$outfits.getOrDefault(name, livingvillages$outfits.get("plains"));
    }
}
