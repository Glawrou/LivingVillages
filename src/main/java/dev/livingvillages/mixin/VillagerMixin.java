package dev.livingvillages.mixin;

import dev.livingvillages.Worker;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Villager.class)
abstract class VillagerMixin {
    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true)
    private void runWorker(ServerLevel level, CallbackInfo ci) {
        Villager worker = (Villager)(Object)this;
        if (Worker.matches(worker) || (worker.tickCount + worker.getId()) % 10 == 0 && Worker.recruitArcher(worker, level)) {
            ci.cancel();
            Worker.tick(worker, level);
        } else if (dev.livingvillages.ConstructionSite.leave(worker, level, null)) {
            ci.cancel();
        }
    }

    @Inject(method = "die", at = @At("TAIL"))
    private void leaveEstate(net.minecraft.world.damagesource.DamageSource source, CallbackInfo ci) {
        Villager worker = (Villager)(Object)this;
        if (Worker.matches(worker) && worker.isDeadOrDying() && worker.level() instanceof ServerLevel level) {
            Worker.died(worker, level);
        }
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void greet(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        Villager worker = (Villager)(Object)this;
        if (Worker.matches(worker)) {
            if (worker.level() instanceof ServerLevel level) Worker.greet(worker, level, player);
            ci.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
