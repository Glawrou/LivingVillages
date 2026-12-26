package dev.livingvillages.stock;

import dev.livingvillages.forestry.Wood;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;

/// Передаёт дефицит заказов в мастерскую и подбирает доступный рецепт изделия или его заготовки.
public final class OrderSupplies {
    private static final String REQUEST = "tradeSupplies";

    /// Сохраняет перечень материалов, которые требуется получить или изготовить.
    /// @param data Сохраняемое состояние жителя.
    /// @param demand Предметы и объёмы заявки.
    public static void request(CompoundTag data, Map<Item, Integer> demand) {
        if (demand.isEmpty()) {
            clear(data);
            return;
        }
        var needed = new CompoundTag();
        demand.forEach((item, count) -> needed.putInt(key(item), count));
        data.put(REQUEST, needed);
    }

    /// Удаляет сохранённую заявку на материалы.
    /// @param data Сохраняемое состояние жителя.
    public static void clear(CompoundTag data) { data.remove(REQUEST); }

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

    /// Составляет рецепты для пополнения припасов.
    /// @param wood Семейство древесины.
    /// @param supplies Рецепты, необходимые хозяйству дополнительно.
    /// @return Рецепты обработки древесины и запрошенных припасов.
    public static List<Recipe> recipes(Wood wood, List<Recipe> supplies) {
        var recipes = new ArrayList<>(supplies);
        recipes.addAll(Recipe.spareWorkstations(wood));
        recipes.addAll(Recipe.professionStations(wood));
        recipes.addAll(Equipment.tools(wood));
        return recipes;
    }

    /// Подбирает доступный вариант рецепта по содержимому контейнера.
    /// @param stock Инвентарь или подготовленный снимок запасов.
    /// @param recipes Допустимые варианты рецептов.
    /// @param recipe Основной рецепт, для которого ищется вариант.
    /// @return Вариант рецепта, который можно изготовить, или null.
    public static Recipe available(Container stock, List<Recipe> recipes, Recipe recipe) {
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
