package dev.livingvillages.mixin;

import dev.livingvillages.resident.Worker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class SleepCollisionMixin {
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void stableSleep(CallbackInfoReturnable<Boolean> result) {
        if ((Object)this instanceof Villager worker && worker.getPose() == Pose.SLEEPING && Worker.matches(worker))
            result.setReturnValue(false);
    }
}
