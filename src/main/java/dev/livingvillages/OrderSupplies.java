package dev.livingvillages;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;

/** Передаёт дефицит заказов в мастерскую и подбирает доступный рецепт изделия или его заготовки. */
final class OrderSupplies {
    private static final String REQUEST = "tradeSupplies";

    static void request(CompoundTag data, Map<Item, Integer> demand) {
        if (demand.isEmpty()) {
            clear(data);
            return;
        }
        var needed = new CompoundTag();
        demand.forEach((item, count) -> needed.putInt(key(item), count));
        data.put(REQUEST, needed);
    }

    static void clear(CompoundTag data) { data.remove(REQUEST); }

    static Recipe choose(CompoundTag data, Container stock, Wood wood, List<Recipe> supplies) {
        if (!data.contains(REQUEST)) return null;
        var needed = data.getCompoundOrEmpty(REQUEST);
        var recipes = recipes(wood, supplies);
        for (var recipe : recipes) {
            if (needed.getIntOr(key(recipe.output().asItem()), 0) <= 0) continue;
            var next = available(stock, recipes, recipe);
            if (next != null) return next;
        }
        return null;
    }

    static List<Recipe> recipes(Wood wood, List<Recipe> supplies) {
        var recipes = new ArrayList<>(supplies);
        recipes.addAll(Recipe.spareWorkstations(wood));
        recipes.addAll(Recipe.professionStations(wood));
        recipes.addAll(Equipment.tools(wood));
        return recipes;
    }

    static Recipe available(Container stock, List<Recipe> recipes, Recipe recipe) {
        if (recipe.ready(stock)) return recipe.canCraft(stock) ? recipe : null;
        for (var input : recipe.ingredients()) {
            if (input.available(stock) >= input.count()) continue;
            var supply = ingredient(stock, recipes, input.preferred().asItem());
            if (supply != null) return supply;
        }
        return null;
    }

    private static Recipe ingredient(Container stock, List<Recipe> recipes, Item item) {
        for (var recipe : recipes) {
            if (recipe.output().asItem() == item) return available(stock, recipes, recipe);
        }
        return null;
    }

    static void produced(CompoundTag data, Recipe recipe) {
        var needed = data.getCompoundOrEmpty(REQUEST);
        var item = key(recipe.output().asItem());
        if (!needed.contains(item)) return;
        int left = needed.getIntOr(item, 0) - recipe.amount();
        if (left > 0) needed.putInt(item, left);
        else needed.remove(item);
        if (needed.isEmpty()) clear(data);
    }

    private static String key(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
}
