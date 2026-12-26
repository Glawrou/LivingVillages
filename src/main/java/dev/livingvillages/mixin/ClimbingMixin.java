package dev.livingvillages.mixin;

import dev.livingvillages.resident.Worker;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Разрешает наземной навигации работника проходить узлы пути на лестнице.
@Mixin(GroundPathNavigation.class)
abstract class ClimbingMixin extends PathNavigation {
    protected ClimbingMixin(Mob mob, Level level) { super(mob, level); }

    @Inject(method = "canUpdatePath", at = @At("RETURN"), cancellable = true)
    private void livingvillages$canClimb(CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && mob instanceof Villager worker && Worker.matches(worker) && worker.onClimbable())
            result.setReturnValue(true);
    }
}
