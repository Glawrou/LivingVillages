package dev.livingvillages.resident;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;

/// Общие действия с блоками в загруженном мире.
public final class WorkAction {
    /// Направляет взгляд работника на текущий рабочий блок.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    public static void look(Villager worker, CompoundTag data, BlockPos pos) {
        if (!data.getBooleanOr("replay", false)) {
            double dx = pos.getX() + .5 - worker.getX(), dz = pos.getZ() + .5 - worker.getZ();
            if (dx * dx + dz * dz > .01) worker.setYBodyRot((float)Math.toDegrees(Math.atan2(-dx, dz)));
            worker.getLookControl().setLookAt(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 75, 75);
        }
    }

    /// Передаёт эффекты разрушения блока и состояние рабочего движения.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    /// @param previous Прежний чертёж или состояние блока перед изменением.
    public static void broken(Villager worker, CompoundTag data, BlockPos pos, BlockState previous) {
        if (data.getBooleanOr("replay", false)) return;
        var level = (ServerLevel)worker.level();
        var sound = previous.getSoundType(level, pos, worker);
        level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS,
            (sound.getVolume() + 1) / 2, sound.getPitch() * .8f);
        if (!WorkDisplay.visible(worker).isEmpty()) data.putLong("hideItem", level.getGameTime() + 6);
        worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }
}
