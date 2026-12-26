package dev.livingvillages.site;

import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/// Освобождает место стройки, не затрагивая приручённых или уже привязанных животных.
public final class SiteClearance {
    /// Убирает траву на площадке лесоруба по сохранённому курсору.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param origin Начало участка в блоках мира.
    /// @return true, если очередь расчистки площадки закончилась.
    public static boolean clearGrass(Villager worker, CompoundTag data, BlockPos origin) {
        var level = (ServerLevel)worker.level();
        int side = PlotLayout.SIZE;
        for (int i = data.getIntOr("grassIndex", 0); i < side * side; i++) {
            var pos = origin.offset(i % side, 0, i / side);
            if (!level.isLoaded(pos)) return false;
            var state = level.getBlockState(pos);
            if (grass(state)) {
                data.putInt("grassIndex", i);
                return clear(worker, data, pos) && level.getBlockState(pos).isAir();
            }
        }
        data.putInt("grassIndex", side * side);
        return true;
    }

    private static boolean grass(BlockState state) {
        return state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
            || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN);
    }

    /// Проверяет до 32 столбцов рабочей площади за вызов и очищает выросшую траву.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @param areas Участки, включённые в обслуживание.
    public static void maintainGrass(ServerLevel level, CompoundTag data, java.util.List<TradePlots.Home> areas) {
        int columns = areas.stream().mapToInt(area -> area.width() * area.width()).sum();
        if (columns == 0) return;
        int cursor = Math.floorMod(data.getIntOr("grassMaintenance", 0), columns);
        int budget = Math.min(32, columns);
        for (int i = 0; i < budget; i++) {
            clearColumn(level, areas, (cursor + i) % columns);
        }
        data.putInt("grassMaintenance", (cursor + budget) % columns);
    }

    private static void clearColumn(ServerLevel level, java.util.List<TradePlots.Home> areas, int index) {
        for (var area : areas) {
            int width = area.width();
            if (index >= width * width) {
                index -= width * width;
                continue;
            }
            var pos = area.origin().offset(index % width, 0, index / width);
            if (!level.isLoaded(pos)) return;
            // Уровень площадки под крышей и верхняя поверхность над домом или выемкой.
            for (int dy = -1; dy <= 1; dy++) removeGrass(level, pos.above(dy));
            var surface = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos).below();
            removeGrass(level, surface);
            return;
        }
    }

    private static void removeGrass(ServerLevel level, BlockPos pos) {
        if (grass(level.getBlockState(pos))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /// Проверяет, можно ли считать блок расчищаемой растительностью.
    /// @param state Состояние проверяемого блока.
    /// @return true для воздуха или растительности, допустимой при расчистке.
    public static boolean vegetation(BlockState state) {
        return state.getFluidState().isEmpty() && (state.canBeReplaced() || state.is(BlockTags.FLOWERS)
            || state.is(net.minecraft.world.level.block.Blocks.WILDFLOWERS)
            || TreeSurvey.naturalLeaf(state));
    }

    /// Освобождает рабочую клетку от допустимых препятствий.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true, если клетка доступна после проверки и расчистки.
    public static boolean clear(Villager worker, CompoundTag data, BlockPos pos) {
        var level = (ServerLevel)worker.level();
        var animals = level.getEntitiesOfClass(Animal.class, new AABB(pos), Animal::isAlive);
        if (!animals.isEmpty()) {
            var animal = animals.getFirst();
            Activity.set(data, "moving_animals");
            if (data.getBooleanOr("replay", false) || animal.isLeashed() || animal.isPassenger()
                || animal.isVehicle() || animal instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()) return false;
            var lot = PlotLayout.of(data);
            if (!Territory.around(lot.origin()).approach(worker, animal.blockPosition(), 1)) return false;
            if (!animal.canHaveALeashAttachedTo(worker)) return false;
            for (int i = 0; i < 9; i++) {
                var target = lot.at((4 + i) % 9, 0, -6);
                if (!level.isLoaded(target)) continue;
                target = TerrainSurface.above(level, target.getX(), target.getZ());
                if (!Access.stand(level, target) || Plots.of(level).protectedAt(target)) continue;
                var path = worker.getNavigation().createPath(target, 0);
                if (path == null || !path.canReach()) continue;
                animal.setLeashedTo(worker, true);
                data.putString("leading", animal.getStringUUID());
                data.putLong("leadTo", target.asLong());
                data.putLong("leadEnd", level.getGameTime() + 600);
                return false;
            }
            return false;
        }
        var state = level.getBlockState(pos);
        if (state.isAir() || !vegetation(state)) return true;
        if (!Territory.around(PlotLayout.of(data).origin()).approachBlock(worker, PlotLayout.of(data).origin(), pos)) return false;
        removeVegetation(worker, data, pos, state);
        return false;
    }

    /// Убирает растительность и передаёт выпавшие материалы в обработку.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @param state Состояние проверяемого блока.
    public static void removeVegetation(Villager worker, CompoundTag data, BlockPos pos, BlockState state) {
        WorkAction.look(worker, data, pos);
        new BlockRemoval(worker, data, pos, state).remove(net.minecraft.world.level.block.Block.UPDATE_ALL);
    }

    /// Продолжает или отменяет вывод животного с участка.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @param cancel true для принудительного прекращения вывода.
    /// @return true, если вывод занимает текущий такт.
    public static boolean lead(Villager worker, ServerLevel level, CompoundTag data, boolean cancel) {
        if (!data.contains("leading")) return false;
        var entity = level.getEntity(java.util.UUID.fromString(data.getStringOr("leading", "")));
        if (entity instanceof Animal animal && animal.getLeashHolder() == worker) {
            var lot = PlotLayout.of(data);
            if (!cancel && lot.contains(animal.blockPosition()) && level.getGameTime() < data.getLongOr("leadEnd", 0)) {
                Activity.set(data, "moving_animals");
                WorkDisplay.show(worker, new ItemStack(Items.LEAD));
                var target = BlockPos.of(data.getLongOr("leadTo", 0));
                if (worker.distanceToSqr(animal) > 36) worker.getNavigation().stop();
                else if (worker.tickCount % 10 == 0 || worker.getNavigation().isDone())
                    worker.getNavigation().moveTo(target.getX() + .5, target.getY(), target.getZ() + .5, Territory.speed(1));
                if (worker.tickCount % 10 == 0) animal.getNavigation().moveTo(worker, 1);
                return true;
            }
            animal.removeLeash();
        }
        data.remove("leading");
        data.remove("leadTo");
        data.remove("leadEnd");
        return false;
    }
}
