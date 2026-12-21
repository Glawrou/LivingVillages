package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

/** Получает недостающие вещи по фактическому содержимому сумки без резервирования запасов. */
record SupplyRun(Villager resident, ServerLevel level, CompoundTag data) {
    boolean collect(Map<Item, Integer> required) {
        return collect(required, 1);
    }

    boolean collect(Map<Item, Integer> required, double speed) {
        return collect(required, speed, false);
    }

    boolean construction(Map<Item, Integer> required) {
        return collect(required, 1, true);
    }

    private boolean collect(Map<Item, Integer> required, double speed, boolean matchingMaterials) {
        var bag = resident.getInventory();
        if (!resident.getMainHandItem().isEmpty() || data.getBooleanOr("replay", false)) return false;
        var missing = new LinkedHashMap<Item, Integer>();
        required.forEach((item, total) -> {
            int need = total - (matchingMaterials ? Furnishings.count(bag, item) : bag.countItem(item));
            if (need > 0 && bag.canAddItem(new ItemStack(item))) missing.put(item, need);
        });
        if (missing.isEmpty()) return false;
        var stock = Plots.of(level).villages().stock();
        String id = data.getStringOr("village", "");
        java.util.function.Predicate<net.minecraft.core.BlockPos> available = pos -> SupplyVisits.available(resident, level, data, pos)
            && (!matchingMaterials || !resident.getUUID().equals(PersonalStorage.owner(level, pos)));
        var sources = matchingMaterials ? stock.findMaterials(level, id, missing, available) : stock.find(level, id, missing, available);
        return sources.stream().anyMatch(source -> SupplyVisits.collect(resident, level, data, source, bag, speed));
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
