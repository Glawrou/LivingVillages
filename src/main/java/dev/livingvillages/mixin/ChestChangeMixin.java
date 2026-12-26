package dev.livingvillages.mixin;

import dev.livingvillages.resident.Worker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Учитывает изменения сундука игроком, воронкой и жителями на сервере.
@Mixin(BlockEntity.class)
abstract class ChestChangeMixin {
    @Inject(method = "setChanged()V", at = @At("TAIL"))
    private void livingvillages$chest(CallbackInfo callback) {
        if ((Object)this instanceof ChestBlockEntity chest && chest.getLevel() instanceof ServerLevel level
            && level.getServer().isSameThread()) Worker.chestChanged(level, chest.getBlockPos());
    }
}
