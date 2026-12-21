package dev.livingvillages;

import net.minecraft.world.Container;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import java.util.List;

record Recipe(ItemLike output, int amount, List<Supply> ingredients) {
    static final long DURATION = 1000L;

    record Supply(ItemLike preferred, TagKey<Item> alternatives, int count) {
        Supply(ItemLike item, int count) { this(item, null, count); }

        int available(Container source) {
            if (alternatives == null) return Furnishings.count(source, preferred.asItem());
            int total = 0;
            for (int i = 0; i < source.getContainerSize(); i++) {
                var stack = source.getItem(i);
                if (stack.is(alternatives)) total += stack.getCount();
            }
            return total;
        }

        boolean take(Stock stock) {
            return alternatives == null ? stock.take(preferred, count) : stock.takeMatching(stack -> stack.is(alternatives), count);
        }
    }

    Recipe(ItemLike output, int amount, ItemLike material, int cost, int sticks) {
        this(output, amount, supplies(material, cost, sticks));
    }

    private static List<Supply> supplies(ItemLike material, int cost, int sticks) {
        var inputs = new java.util.ArrayList<Supply>(2);
        if (cost > 0) inputs.add(new Supply(material, cost));
        if (sticks > 0) inputs.add(new Supply(Items.STICK, sticks));
        return List.copyOf(inputs);
    }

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

    static List<Recipe> spareWorkstations(Wood wood) {
        return List.of(new Recipe(Items.COMPOSTER, 1, wood.block("slab"), 7, 0),
            new Recipe(Items.CRAFTING_TABLE, 1, wood.block("planks"), 4, 0));
    }

    static List<Recipe> professionStations(Wood wood) {
        var stations = LivingVillages.WORKSTATIONS;
        return List.of(
            new Recipe(stations.chopping.get(), 1, List.of(
                new Supply(wood.block("log"), ItemTags.LOGS, 1), new Supply(Items.WOODEN_AXE, 1))),
            new Recipe(stations.wheat.get(), 1, List.of(new Supply(Items.COMPOSTER, 1), new Supply(Items.WOODEN_HOE, 1))),
            new Recipe(stations.miner.get(), 1, List.of(
                new Supply(wood.block("planks"), ItemTags.PLANKS, 3), new Supply(Items.WOODEN_PICKAXE, 1))));
    }

    private boolean enoughAfterCrafting(Container source, int needed) {
        return source.countItem(output.asItem()) + amount * ingredients.getFirst().available(source) >= needed;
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
        return ingredients.stream().allMatch(input -> input.available(source) >= input.count());
    }

    private Stock prepared(Container source) {
        Stock stock = new Stock(source);
        for (var input : ingredients) if (!input.take(stock)) return null;
        return stock.add(List.of(new ItemStack(output, amount))) ? stock : null;
    }

    boolean canCraft(Container source) {
        return prepared(source) != null;
    }

    boolean craft(Container source) {
        var stock = prepared(source);
        if (stock == null) return false;
        stock.commit();
        return true;
    }
}
