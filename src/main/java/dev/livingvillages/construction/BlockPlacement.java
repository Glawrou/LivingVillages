package dev.livingvillages.construction;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/// Общее действие установки. Вызывающая задача проверяет материалы и разрешение на замену блока.
public final class BlockPlacement {
    /// Устанавливает рабочую станцию после подготовки клетки и подхода жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    /// @param state Состояние блока.
    /// @param ticks Прогресс установки при фоновой симуляции в сотых долях игрового такта.
    /// @return true, если станция установлена.
    public static boolean station(Villager worker, CompoundTag data, BlockPos pos, BlockState state, long ticks) {
        var level = (ServerLevel)worker.level();
        boolean chest = state.is(Blocks.CHEST);
        Activity.set(data, chest ? "carrying_chest" : "carrying_bench");
        WorkDisplay.show(worker, new ItemStack(state.getBlock()));
        if (!TerrainSurface.replaceable(level, pos)) {
            data.putString("blocked", "occupied");
            return false;
        }
        if (!data.getBooleanOr("replay", false)) {
            var lot = PlotLayout.of(data);
            boolean close = pos.equals(lot.store()) || pos.equals(lot.bench())
                || worker.getBoundingBox().intersects(new AABB(pos));
            if (close ? !DryRoute.approach(worker, level, Territory.around(lot.origin()), pos)
                      : !Access.reach(worker, data, pos)) return false;
            worker.getNavigation().stop();
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty()) return false;
        }
        Activity.set(data, chest ? "placing_chest" : "placing_bench");
        int flags = chest ? Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE : Block.UPDATE_ALL;
        if (!place(worker, data, pos, state, flags, ticks)) return false;
        if (chest) new PersonalStorage(level, worker).mark(pos);
        else new HouseSites(level, worker, data).bind(pos);
        data.remove("blocked");
        return true;
    }

    /// Выполняет очередной шаг установки блока по сохранённому таймеру работы.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    /// @param state Состояние блока.
    /// @param flags Флаги обновления блока Minecraft.
    /// @param ticks Прогресс установки при фоновой симуляции в сотых долях игрового такта.
    /// @return true, если нужные блоки установлены.
    public static boolean place(Villager worker, CompoundTag data, BlockPos pos, BlockState state, int flags, long ticks) {
        return place(worker, data, List.of(pos), state, flags, ticks);
    }

    /// Устанавливает предмет как блок с помощью действия жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    /// @param stack Проверяемая стопка предметов.
    /// @return true, если размещение выполнено.
    public static boolean placeItem(Villager worker, CompoundTag data, BlockPos pos, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        var level = (ServerLevel)worker.level();
        WorkAction.look(worker, data, pos);
        var context = new DirectionalPlaceContext(level, pos, Direction.fromYRot(worker.yBodyRot), stack, Direction.UP);
        if (!item.place(context).consumesAction()) return false;
        worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        return true;
    }

    // Четыре саженца большого дерева обрабатываются одной неделимой группой.
    /// Выполняет очередной шаг установки блока по сохранённому таймеру работы.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @param cells Клетки для установки в координатах мира.
    /// @param state Состояние блока.
    /// @param flags Флаги обновления блока Minecraft.
    /// @param ticks Прогресс установки при фоновой симуляции в сотых долях игрового такта.
    /// @return true, если нужные блоки установлены.
    public static boolean place(Villager worker, CompoundTag data, List<BlockPos> cells, BlockState state, int flags, long ticks) {
        var level = (ServerLevel)worker.level();
        boolean replay = data.getBooleanOr("replay", false);
        var first = cells.getFirst();
        long now = level.getGameTime();
        int id = Block.getId(state);
        boolean continuing = data.getLongOr("placeAt", Long.MIN_VALUE) == first.asLong()
            && data.getIntOr("placeState", -1) == id && (replay || data.getLongOr("placeTick", -2) >= now - 1);
        long elapsed = continuing ? data.getLongOr("place", 0) : 0;
        var focus = cells.get((int)Math.min(cells.size() - 1, elapsed / 1000));
        WorkAction.look(worker, data, focus);
        if (!replay) worker.setYRot(worker.yBodyRot);
        WorkDisplay.show(worker, new ItemStack(state.getBlock()));
        elapsed += replay ? ticks : 100;
        data.putLong("placeAt", first.asLong());
        data.putInt("placeState", id);
        data.putLong("placeTick", now);
        data.putLong("place", elapsed);
        if (elapsed < 1000L * cells.size()) return false;
        data.remove("place");
        data.remove("placeAt");
        data.remove("placeState");
        data.remove("placeTick");
        var previous = cells.stream().map(level::getBlockState).toList();
        for (int i = 0; i < cells.size(); i++) {
            if (!level.setBlock(cells.get(i), state, flags)) {
                for (int k = i - 1; k >= 0; k--) level.setBlock(cells.get(k), previous.get(k), flags);
                return false;
            }
        }
        if (!replay) {
            var sound = state.getSoundType(level, focus, worker);
            level.playSound(null, focus, sound.getPlaceSound(), SoundSource.BLOCKS, 1, .8f);
            worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            WorkDisplay.show(worker, ItemStack.EMPTY);
        }
        return true;
    }
}
