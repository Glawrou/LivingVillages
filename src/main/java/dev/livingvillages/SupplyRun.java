package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

import java.util.LinkedHashMap;
import java.util.Map;

/** Получает недостающие вещи по фактическому содержимому сумки без резервирования запасов. */
record SupplyRun(Villager resident, ServerLevel level, CompoundTag data) {
    boolean collect(Map<Item, Integer> required) {
        return collect(required, 1);
    }

    boolean collect(Map<Item, Integer> required, double speed) {
        var bag = resident.getInventory();
        if (!resident.getMainHandItem().isEmpty() || data.getBooleanOr("replay", false)) return false;
        var missing = new LinkedHashMap<Item, Integer>();
        required.forEach((item, total) -> {
            int need = total - bag.countItem(item);
            if (need > 0 && bag.canAddItem(new ItemStack(item))) missing.put(item, need);
        });
        if (missing.isEmpty()) return false;
        var area = Territory.around(PlotLayout.of(data).origin());
        var stock = Plots.of(level).villages().stock();
        String id = data.getStringOr("village", "");
        var skipped = new RouteCooldown(data, "avoidStores", level.getGameTime());
        var sources = stock.find(level, id, missing, pos -> area.contains(pos) && skipped.allows(pos));
        if (sources.isEmpty()) return false;
        var source = sources.getFirst();
        Activity.set(data, "collecting");
        if (!Access.chest(resident, data, source.pos(), speed)) {
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == source.pos().asLong()) skipped.defer(source.pos());
            return true;
        }
        var taken = stock.transfer(level, id, source, bag);
        if (!taken.isEmpty()) {
            WorkDisplay.show(resident, taken);
            resident.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        } else skipped.defer(source.pos());
        return true;
    }

    ItemStack askForApple() {
        String id = data.getStringOr("village", "");
        if (id.isEmpty() || resident.tickCount % 20 != 0) return ItemStack.EMPTY;
        for (var donor : level.getEntitiesOfClass(Villager.class, resident.getBoundingBox().inflate(3))) {
            if (donor == resident || !donor.isAlive() || !LivingVillages.isWorker(donor) || donor.isSleeping()
                || !resident.hasLineOfSight(donor) || donor.getInventory().countItem(Items.APPLE) <= 1) continue;
            if (id.equals(Worker.state(donor, level).getStringOr("village", ""))) {
                return donor.getInventory().removeItemType(Items.APPLE, 1);
            }
        }
        return ItemStack.EMPTY;
    }
}
