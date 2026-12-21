package dev.livingvillages;

import net.minecraft.world.item.DyeColor;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Чертёж задаёт вид мебели, а деревня выбирает цвет независимо от цвета материала. */
final class Furnishings {
    private Furnishings() {}

    static TagKey<Item> family(Item item) {
        if (item == Blocks.BED.pick(DyeColor.WHITE).asItem()) return ItemTags.BEDS;
        if (item == Blocks.CARPET.pick(DyeColor.WHITE).asItem()) return ItemTags.WOOL_CARPETS;
        if (item == Blocks.BANNER.pick(DyeColor.WHITE).asItem()) return ItemTags.BANNERS;
        return null;
    }

    static boolean accepts(Item required, ItemStack stack) {
        var tag = family(required);
        return tag == null ? stack.is(required) : stack.is(tag) && (tag != ItemTags.BEDS || !stack.is(Items.STRAW_BED));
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
        var type = family(item);
        var blocks = type == ItemTags.BEDS ? Blocks.BED : type == ItemTags.BANNERS
            ? (state.getBlock() instanceof WallBannerBlock ? Blocks.WALL_BANNER : Blocks.BANNER) : Blocks.CARPET;
        return blocks.pick(DyeColor.byName(color, DyeColor.WHITE)).withPropertiesOf(state);
    }

    static boolean matches(BlockState plan, BlockState actual) {
        var tag = family(plan.getBlock().asItem());
        var item = actual.getBlock().asItem();
        return tag != null && item.builtInRegistryHolder().is(tag) && (tag != ItemTags.BEDS || item != Items.STRAW_BED);
    }

    static void applyBanner(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, String village) {
        if (!(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity banner)) return;
        var flag = Plots.of(level).villages().flag(village);
        if (!flag.contains("base")) return;
        var stack = banner.getItem();
        var layers = VillageStyle.bannerPatterns(level.registryAccess(), flag);
        if (layers.equals(banner.getPatterns())) return;
        stack.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, layers);
        banner.applyComponentsFromItemStack(stack);
        banner.setChanged();
        var state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }
}
