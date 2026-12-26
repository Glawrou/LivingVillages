package dev.livingvillages.construction;

import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/// Утрамбовывает подходящий грунт на месте дорожки без материалов и проверок инструмента.
final class Roadwork {
    static boolean canShape(ServerLevel level, BlockPos pos, BlockState current) {
        if (!level.isLoaded(pos.above()) || !current.getFluidState().isEmpty()) return false;
        return (current.is(Blocks.DIRT) || current.is(Blocks.GRASS_BLOCK) || current.is(Blocks.COARSE_DIRT)
            || current.is(Blocks.ROOTED_DIRT) || current.is(Blocks.PODZOL) || current.is(Blocks.MYCELIUM))
            && Blocks.DIRT_PATH.defaultBlockState().canSurvive(level, pos);
    }

    static boolean shape(Villager worker, ServerLevel level, CompoundTag data, BlockPos origin, BlockPos pos, long ticks) {
        if (!level.isLoaded(pos)) return false;
        var current = level.getBlockState(pos);
        if (!canShape(level, pos, current)) return true;
        if (!data.getBooleanOr("replay", false) && !Territory.enter(worker, level, pos)
            || !Territory.around(pos).approachBlock(worker, origin, pos)) return false;
        Activity.set(data, "building");
        return level.getBlockState(pos) == current && BlockPlacement.place(worker, data, pos,
            Blocks.DIRT_PATH.defaultBlockState(), Block.UPDATE_ALL, ticks);
    }
}
