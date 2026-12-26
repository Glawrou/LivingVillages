package dev.livingvillages.construction;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

/// Убирает книги жильца на ближайшую к его рабочему месту личную полку.
public final class HouseBooks {
    /// Относит книгу из инвентаря жителя на ближайшую личную полку.
    /// @param resident Житель, участвующий в операции.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если житель подошёл к полке или убрал книгу на неё.
    public static boolean store(Villager resident, ServerLevel level, CompoundTag data) {
        if (data.getIntOr("tier", 0) < 14 || !data.contains("bench")) return false;
        var lot = PlotLayout.of(data);
        var station = BlockPos.of(data.getLongOr("bench", 0));
        BlockPos shelfPos = null;
        double closest = Double.POSITIVE_INFINITY;
        for (var part : Blueprint.current(data).parts()) {
            if (!part.state().is(Blocks.CHISELED_BOOKSHELF)) continue;
            var pos = lot.origin().offset(part.offset());
            double distance = station.distSqr(pos);
            if (distance >= closest) continue;
            closest = distance;
            shelfPos = pos;
        }
        if (shelfPos == null || !level.isLoaded(shelfPos)
            || !(level.getBlockEntity(shelfPos) instanceof ChiseledBookShelfBlockEntity shelf)) return false;
        int slot = 0;
        while (slot < shelf.getContainerSize() && !shelf.getItem(slot).isEmpty()) slot++;
        if (slot == shelf.getContainerSize()) return false;
        var bag = resident.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            var stack = bag.getItem(i);
            if (stack.isEmpty() || !shelf.acceptsItemType(stack)) continue;
            if (!Access.beside(resident, data, shelfPos, Territory.around(lot.origin())))
                return !data.contains("unreachable");
            Activity.set(data, "depositing");
            shelf.setItem(slot, stack.copyWithCount(1));
            bag.removeItem(i, 1);
            return true;
        }
        return false;
    }
}
