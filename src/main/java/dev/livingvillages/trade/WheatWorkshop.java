package dev.livingvillages.trade;

import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/// Перерабатывает урожай в хлеб, снопы и соломенные кровати для каждого сундука.
record WheatWorkshop(Villager worker, ServerLevel level, CompoundTag data) {
    private static final Recipe HAY = new Recipe(Items.HAY_BLOCK, 1, Items.WHEAT, 9, 0);
    private static final Recipe BED = new Recipe(Items.STRAW_BED, 4, Items.HAY_BLOCK, 3, 0);
    private static final Recipe BREAD = new Recipe(Items.BREAD, 1, Items.WHEAT, 3, 0);

    boolean produce() {
        var station = BlockPos.of(data.getLongOr("bench", 0));
        if (!level.isLoaded(station) || !Trade.WHEAT_FARMER.matchesStation(level.getBlockState(station))) return false;
        var storage = new PersonalStorage(level, worker);
        for (var pos : HouseSites.stores(data)) {
            var chest = storage.at(pos);
            if (chest == null || storage.inUse(pos)) continue;
            int missingBeds = BED.amount() - chest.countItem(Items.STRAW_BED);
            if (missingBeds > 0 && worker.getInventory().countItem(Items.STRAW_BED) > 0
                && storeBeds(chest, pos, missingBeds)) return true;
            var recipe = choose(chest);
            if (recipe == null) continue;
            if (!Access.station(worker, data, station)) return data.getLongOr("unreachable", Long.MIN_VALUE) != station.asLong();
            if (Recipe.advance(data, "wheat_" + recipe.output(), Needs.speed(data))) {
                if (recipe == BED) craftBeds(chest, missingBeds);
                else recipe.craft(chest);
            }
            return true;
        }
        return false;
    }

    private boolean storeBeds(Container chest, BlockPos pos, int missing) {
        var store = new Stock(chest);
        var inventory = worker.getInventory();
        int amount = store.insert(new ItemStack(Items.STRAW_BED, Math.min(missing, inventory.countItem(Items.STRAW_BED))));
        if (amount == 0) return false;
        if (!Access.chest(worker, data, pos, 1)) return data.getLongOr("unreachable", Long.MIN_VALUE) != pos.asLong();
        var bag = new Stock(inventory);
        if (!bag.take(Items.STRAW_BED, amount)) return false;
        bag.commit();
        store.commit();
        return true;
    }

    private void craftBeds(Container chest, int missing) {
        var store = new Stock(chest);
        if (!BED.ingredients().getFirst().take(store)) return;
        int amount = store.insert(new ItemStack(Items.STRAW_BED, missing));
        if (amount == 0) return;
        int spare = BED.amount() - amount;
        var bag = new Stock(worker.getInventory());
        if (spare > 0 && !bag.add(List.of(new ItemStack(Items.STRAW_BED, spare)))) return;
        store.commit();
        bag.commit();
    }

    private static Recipe choose(Container chest) {
        if (chest.countItem(Items.STRAW_BED) < BED.amount() && BED.canCraft(chest)) return BED;
        if (chest.countItem(Items.BREAD) < 8 && BREAD.canCraft(chest)) return BREAD;
        return chest.countItem(Items.HAY_BLOCK) < 64 && HAY.canCraft(chest) ? HAY : null;
    }
}
