package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;

/** Общие действия с блоками в загруженном мире. */
final class WorkAction {
    static void look(Villager worker, CompoundTag data, BlockPos pos) {
        if (!data.getBooleanOr("replay", false)) {
            worker.getLookControl().setLookAt(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 75, 75);
        }
    }

    static void broken(Villager worker, CompoundTag data, BlockPos pos, BlockState previous) {
        if (data.getBooleanOr("replay", false)) return;
        var level = (ServerLevel)worker.level();
        var sound = previous.getSoundType(level, pos, worker);
        level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS,
            (sound.getVolume() + 1) / 2, sound.getPitch() * .8f);
        worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }
}
