package dev.livingvillages;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import java.util.List;

record Recipe(ItemLike output, int amount, ItemLike material, int cost, int sticks) {
    static final long DURATION = 1000L;

    static boolean advance(net.minecraft.nbt.CompoundTag data, String task, long ticks) {
        Activity.set(data, "crafting");
        long elapsed = ticks;
        if (task.equals(data.getStringOr("task", ""))) elapsed += data.getLongOr("craft", 0);
        data.putString("task", task);
        data.putLong("craft", elapsed % DURATION);
        return elapsed >= DURATION;
    }
    private static final List<Recipe> PLANKS = java.util.stream.Stream.of("oak", "birch", "spruce",
        "dark_oak", "pale_oak", "acacia", "jungle", "cherry", "mangrove")
        .map(Wood::new).map(Recipe::planks).toList();

    static Recipe planks(Wood wood) {
        return new Recipe(wood.block("planks"), 4, wood.block("log"), 1, 0);
    }

    static Recipe sticks(Wood wood) {
        return new Recipe(Items.STICK, 4, wood.block("planks"), 2, 0);
    }

    private boolean enoughAfterCrafting(Container source, int needed) {
        return source.countItem(output.asItem()) + amount * source.countItem(material.asItem()) >= needed;
    }

    static Recipe stationPlanks(Wood local, Container source, int needed, boolean initial) {
        var preferred = planks(local);
        if (!initial || preferred.enoughAfterCrafting(source, needed)) return preferred;
        for (var recipe : PLANKS) {
            if (recipe.enoughAfterCrafting(source, needed)) return recipe;
        }
        return preferred;
    }

    static List<Recipe> supplies(Wood wood) {
        var plank = wood.block("planks");
        return List.of(planks(wood),
            sticks(wood),
            new Recipe(wood.block("sign"), 3, plank, 6, 1),
            new Recipe(Items.CHEST, 1, plank, 8, 0),
            new Recipe(Items.LADDER, 3, plank, 0, 7),
            new Recipe(wood.block("slab"), 6, plank, 3, 0),
            new Recipe(wood.block("stairs"), 4, plank, 6, 0),
            new Recipe(wood.block("door"), 3, plank, 6, 0),
            new Recipe(wood.block("trapdoor"), 2, plank, 6, 0),
            new Recipe(wood.block("fence"), 3, plank, 4, 2),
            new Recipe(wood.block("fence_gate"), 1, plank, 2, 4));
    }

    boolean ready(Container source) {
        return source.countItem(material.asItem()) >= cost && source.countItem(Items.STICK) >= sticks;
    }

    boolean craft(Container source) {
        Stock stock = new Stock(source);
        if (cost > 0 && !stock.take(material, cost)) return false;
        if (sticks > 0 && !stock.take(Items.STICK, sticks)) return false;
        if (!stock.add(List.of(new ItemStack(output, amount)))) return false;
        stock.commit();
        return true;
    }
}
