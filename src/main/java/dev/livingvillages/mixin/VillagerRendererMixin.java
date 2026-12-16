package dev.livingvillages.mixin;

import dev.livingvillages.ArmPose;
import dev.livingvillages.Worker;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerRenderer.class)
abstract class VillagerRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/npc/villager/Villager;Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;F)V", at = @At("TAIL"))
    private void capture(Villager entity, VillagerRenderState state, float partial, CallbackInfo ci) {
        state.setRenderData(ArmPose.KEY, Worker.matches(entity)
            ? new ArmPose(entity.getSwingAnimation(partial), entity.isUsingItem()) : null);
    }
}
