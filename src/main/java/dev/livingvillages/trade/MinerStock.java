package dev.livingvillages.trade;

import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Recipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;

/// Правила пополнения запасов шахтёра у рабочего блока.
record MinerStock(Villager worker, ServerLevel level, CompoundTag data, BlockPos station) {
    private static final Recipe COAL_TORCH = new Recipe(Items.TORCH, 4, Items.COAL, 1, 1);
    private static final Recipe CHARCOAL_TORCH = new Recipe(Items.TORCH, 4, Items.CHARCOAL, 1, 1);
    private static final List<Recipe> ROUGH = List.of(new Recipe(Items.COBBLESTONE_STAIRS, 4, Items.COBBLESTONE, 6, 0),
        new Recipe(Items.COBBLESTONE_SLAB, 6, Items.COBBLESTONE, 3, 0));
    private static final List<Recipe> STONE = List.of(new Recipe(Items.STONE_STAIRS, 4, Items.STONE, 6, 0),
        new Recipe(Items.STONE_SLAB, 6, Items.STONE, 3, 0));

    static boolean stoneAge(CompoundTag data) {
        return Equipment.requiredRank(data.getIntOr("tier", 0)) >= Equipment.requiredRank(4);
    }

    boolean produce(boolean stoneAge) {
        var storage = new PersonalStorage(level, worker);
        var bag = worker.getInventory();
        for (var pos : HouseSites.stores(data)) {
            var chest = storage.at(pos);
            if (chest == null || storage.inUse(pos)) continue;
            var supplies = new CompoundContainer(chest, bag);
            boolean torches = chest.countItem(Items.TORCH) < 64;
            var recipe = torches && COAL_TORCH.canCraft(supplies) ? COAL_TORCH : null;
            if (recipe == null && torches && CHARCOAL_TORCH.canCraft(supplies)) recipe = CHARCOAL_TORCH;
            if (recipe == null && torches && supplies.countItem(Items.STICK) == 0
                && supplies.countItem(Items.COAL) + supplies.countItem(Items.CHARCOAL) > 0) {
                var sticks = Recipe.sticks(Wood.of(data));
                if (sticks.canCraft(supplies)) recipe = sticks;
            }
            if (recipe == null) recipe = buildingRecipe(chest, supplies, ROUGH);
            if (recipe == null && stoneAge) recipe = buildingRecipe(chest, supplies, STONE);
            if (recipe == null) continue;
            if (!Access.station(worker, data, station)) return data.getLongOr("unreachable", Long.MIN_VALUE) != station.asLong();
            if (Recipe.advance(data, "minerStock_" + recipe.output(), Needs.speed(data))) recipe.craft(supplies);
            return true;
        }
        return false;
    }

    private static Recipe buildingRecipe(net.minecraft.world.Container chest, net.minecraft.world.Container storage,
            List<Recipe> recipes) {
        for (var recipe : recipes) {
            if (chest.countItem(recipe.output().asItem()) < 24 && recipe.canCraft(storage)) return recipe;
        }
        return null;
    }
}
