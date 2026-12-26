package dev.livingvillages.mixin;

import dev.livingvillages.client.house.HouseSignLanguage;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Подготавливает для клиента обе стороны старой подвесной таблички дома.
@Mixin(AbstractSignRenderer.class)
abstract class HouseSignRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/SignBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At("TAIL"))
    private void mirrorLegacyHouseText(SignBlockEntity sign, SignRenderState state, float tick, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay overlay, CallbackInfo callback) {
        if (!(sign instanceof HangingSignBlockEntity)) return;
        state.frontText = HouseSignLanguage.hangingText(state.frontText);
        state.backText = HouseSignLanguage.hangingText(state.backText);
        if (HouseSignLanguage.houseText(state.frontText) && (state.backText == null || !state.backText.hasMessage(false)))
            state.backText = state.frontText;
    }
}
