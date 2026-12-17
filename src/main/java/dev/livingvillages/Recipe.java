package dev.livingvillages;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import java.util.List;

record Recipe(ItemLike output, int amount, ItemLike material, int cost, int sticks) {
    static List<Recipe> supplies(Wood wood) {
        var plank = wood.block("planks");
        return List.of(new Recipe(plank, 4, wood.block("log"), 1, 0),
            new Recipe(Items.STICK, 4, plank, 2, 0),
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
