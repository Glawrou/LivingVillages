package dev.livingvillages.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import dev.livingvillages.resident.Worker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.StrawBedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class StrawBedWakeMixin {
    @WrapWithCondition(method = "lambda$stopSleeping$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/AbstractBedBlock;onStopSleeping(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private boolean preserveResidentsBed(AbstractBedBlock bed, Level level, BlockPos pos) {
        return !(bed instanceof StrawBedBlock && (Object)this instanceof Villager resident && Worker.matches(resident));
    }
}
