package dev.livingvillages;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;

final class Equipment {
    private static final List<Item> AXES = List.of(Items.WOODEN_AXE, Items.GOLDEN_AXE, Items.STONE_AXE,
        Items.COPPER_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE);

    static ItemStack axe(CompoundTag data) {
        int rank = data.getIntOr("axe", -1);
        return rank < 0 || rank >= AXES.size() ? ItemStack.EMPTY : new ItemStack(AXES.get(rank));
    }

    static void visit(Container chest, CompoundTag data) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (stack.isEmpty() || stack.isDamaged() || stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME)) continue;
            int rank = AXES.indexOf(stack.getItem());
            if (rank > data.getIntOr("axe", -1)) {
                data.putInt("axe", rank);
                chest.removeItem(i, 1);
            } else if (stack.is(Items.SHEARS) && !data.getBooleanOr("shears", false)) {
                data.putBoolean("shears", true);
                chest.removeItem(i, 1);
            }
        }
    }

    static int nextTier(CompoundTag data) {
        int rank = data.getIntOr("axe", -1);
        return switch (data.getIntOr("tier", 0)) {
            case 1 -> rank >= AXES.indexOf(Items.STONE_AXE) ? 2 : 0;
            case 2 -> rank >= AXES.indexOf(Items.IRON_AXE) && data.getBooleanOr("shears", false) ? 3 : 0;
            default -> 0;
        };
    }

    static List<Recipe> tools(Wood wood) {
        var plank = wood.block("planks");
        return List.of(new Recipe(Items.WOODEN_AXE, 1, plank, 3, 2),
            new Recipe(Items.WOODEN_PICKAXE, 1, plank, 3, 2),
            new Recipe(Items.WOODEN_HOE, 1, plank, 2, 2),
            new Recipe(Items.WOODEN_SWORD, 1, plank, 2, 1),
            new Recipe(Items.WOODEN_SPEAR, 1, plank, 1, 2));
    }
}
