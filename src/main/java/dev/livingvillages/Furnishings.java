package dev.livingvillages;

import net.minecraft.world.item.DyeColor;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Чертёж задаёт вид мебели, а деревня выбирает цвет независимо от цвета материала. */
final class Furnishings {
    private Furnishings() {}

    static TagKey<Item> family(Item item) {
        if (item == Blocks.BED.pick(DyeColor.WHITE).asItem()) return ItemTags.BEDS;
        if (item == Blocks.CARPET.pick(DyeColor.WHITE).asItem()) return ItemTags.WOOL_CARPETS;
        return null;
    }

    static boolean accepts(Item required, ItemStack stack) {
        var tag = family(required);
        return tag == null ? stack.is(required) : stack.is(tag);
    }

    static int count(Container container, Item required) {
        if (family(required) == null) return container.countItem(required);
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            var stack = container.getItem(i);
            if (accepts(required, stack)) total += stack.getCount();
        }
        return total;
    }

    static BlockState colored(BlockState state, String color) {
        var item = state.getBlock().asItem();
        if (family(item) == null || color.isEmpty()) return state;
        var blocks = family(item) == ItemTags.BEDS ? Blocks.BED : Blocks.CARPET;
        return blocks.pick(DyeColor.byName(color, DyeColor.WHITE)).withPropertiesOf(state);
    }

    static boolean matches(BlockState plan, BlockState actual) {
        var tag = family(plan.getBlock().asItem());
        return tag != null && actual.getBlock().asItem().builtInRegistryHolder().is(tag);
    }
}
