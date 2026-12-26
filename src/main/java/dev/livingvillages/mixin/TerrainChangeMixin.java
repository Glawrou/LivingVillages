package dev.livingvillages.mixin;

import dev.livingvillages.resident.Worker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Уведомляет кеш о реальной замене блока игроком, жителем или самим миром.
@Mixin(LevelChunk.class)
abstract class TerrainChangeMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void livingvillages$changed(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> result) {
        if (result.getReturnValue() != null && result.getReturnValue() != state
            && ((LevelChunk)(Object)this).getLevel() instanceof ServerLevel level && level.getServer().isSameThread()) {
            Worker.terrainChanged(level, pos);
            Worker.postChanged(level, pos, result.getReturnValue(), state);
        }
    }
}
