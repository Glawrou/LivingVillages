package dev.livingvillages;

import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Определяет запасы лесоруба, потребность в листве и очередной рецепт по материалам дома. */
final class LumberjackProduction implements Production {
    private final CompoundTag data;
    private final Blueprint.Series plans;
    private final Wood wood;

    LumberjackProduction(CompoundTag data, Blueprint.Series plans) {
        this.data = data;
        this.plans = plans;
        wood = plans.wood();
    }

    /** Возвращает число предметов данного вида, нужных для одной посадки или питания.
     * @param stack проверяемый стак
     * @return количество, которое следует оставить в сумке
     */
    @Override
    public int keep(ItemStack stack) {
        return stack.is(wood.seed().asItem()) ? wood.width() * wood.width() : stack.is(Items.APPLE) ? 3 : 0;
    }

    /** Возвращает один экземпляр бревна местной породы для проверки вместимости сумки или склада. */
    @Override
    public ItemStack product() {
        return new ItemStack(wood.block("log"));
    }

    private int targetStock(Item item, int boxes) {
        if (item == wood.block("planks").asItem() || item == wood.block("log").asItem()
            || item == wood.block("slab").asItem() || item == wood.block("stairs").asItem()) {
            return 64 * Math.max(1, 2 * boxes);
        }
        return Integer.getInteger("livingvillages.stock", 8);
    }

    /** Обновляет потребность в листве с учётом следующего улучшения дома.
     * @param chest доступные запасы
     * @return истина, если добыча не нужна или на складе нет места для бревна
     */
    @Override
    public boolean stocked(Container chest) {
        int reserve = targetStock(wood.block("log").asItem(), chest.getContainerSize() / 27);
        int next = Equipment.nextTier(data);
        int leaves = Integer.getInteger("livingvillages.stock", 8);
        if (next > 0) {
            var bill = Upgrade.to(plans.at(next)).needed();
            reserve = Math.max(reserve, bill.getOrDefault(wood.block("log").asItem(), 0) + 1);
            leaves = Math.max(leaves, bill.getOrDefault(wood.block("leaves").asItem(), 0));
        }
        int missing = leaves - chest.countItem(wood.block("leaves").asItem());
        data.putInt("leafDemand", Math.clamp(missing, 0, 16));
        boolean needLeaves = missing > 0 && Equipment.canShear(data);
        return (!needLeaves && chest.countItem(wood.block("log").asItem()) >= reserve)
            || !new Stock(chest).add(java.util.List.of(product()));
    }

    /** Подбирает рецепт инструмента, стройматериала или запасов лесоруба.
     * @param chest хранилище с доступными материалами
     * @param currentBill потребности текущей постройки
     * @return следующий рецепт или null при отсутствии работы
     */
    @Override
    public Recipe choose(Container chest, Map<Item, Integer> currentBill) {
        int tier = data.getIntOr("tier", 0);
        var recipes = Recipe.supplies(wood);
        if (!data.contains("axe")) {
            var axe = Equipment.tools(wood).getFirst();
            if (axe.ready(chest)) return axe;
            if (chest.countItem(Items.STICK) < 2 && recipes.get(1).ready(chest)) return recipes.get(1);
            return recipes.getFirst().ready(chest) ? recipes.getFirst() : null;
        }
        int next = Equipment.nextTier(data);
        if (next > 0 && !externalsReady(chest, plans.at(next), recipes)) next = 0;
        var bill = next == 0 ? currentBill : Upgrade.to(plans.at(next)).needed();
        if (tier > 0 && next == 0) {
            for (var tool : Equipment.tools(wood)) {
                if (tool.output() != Items.WOODEN_AXE && chest.countItem(tool.output().asItem()) == 0
                    && tool.ready(chest)) return tool;
            }
        }
        for (var recipe : recipes) {
            var item = recipe.output().asItem();
            int target = targetStock(item, chest.getContainerSize() / 27);
            if (next > 0) {
                target = bill.getOrDefault(item, 0);
                if (item == wood.block("planks").asItem()) {
                    if (chest.countItem(wood.block("log").asItem()) <= bill.getOrDefault(wood.block("log").asItem(), 0)) continue;
                    if (tier > 0) target += 8 * TemporaryStorage.required(chest, plans.at(tier));
                    target += 8;
                }
                if (item == Items.STICK) target = 8;
                if (item == Items.CHEST && tier > 0) target = plans.at(next).chests().size() - plans.at(tier).chests().size();
            } else if (item == Items.CHEST) target = 0;
            if (chest.countItem(item) < target && recipe.ready(chest)) return recipe;
        }
        return null;
    }

    private boolean externalsReady(Container chest, Blueprint target, java.util.List<Recipe> recipes) {
        for (var e : Upgrade.to(target).needed().entrySet()) {
            var item = e.getKey();
            if (item == wood.block("log").asItem() || item == wood.block("leaves").asItem()
                || recipes.stream().anyMatch(r -> r.output().asItem() == item)) continue;
            if (Furnishings.count(chest, item) < e.getValue()) return false;
        }
        return true;
    }
}
