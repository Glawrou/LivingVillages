package dev.livingvillages;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;

/** Углубляет открытый забой по полосам, оставляя лестничный ход к поверхности. */
record Quarry(Villager worker, ServerLevel level, CompoundTag data, BlockPos corner) {
    private static final List<Item> PICKS = List.of(Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE,
        Items.COPPER_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);
    private static final Recipe STAIRS = new Recipe(Items.COBBLESTONE_STAIRS, 4, Items.COBBLESTONE, 6, 0);

    static int rank(Villager worker) {
        for (int i = PICKS.size() - 1; i >= 0; i--) {
            if (worker.getInventory().countItem(PICKS.get(i)) > 0) return i;
        }
        return -1;
    }

    static boolean pick(ItemStack stack) { return PICKS.contains(stack.getItem()); }
    static Item required(int tier) { return PICKS.get(Equipment.requiredRank(tier)); }
    static ItemStack tool(Villager worker) {
        int rank = rank(worker);
        return rank < 0 ? ItemStack.EMPTY : new ItemStack(PICKS.get(rank));
    }

    void advance() {
        var pick = tool(worker);
        if (pick.isEmpty()) return;
        int row = data.getIntOr("quarryRow", 0);
        if (row >= 10) return;
        int floor = corner.getY() - row - 2;
        int cursor = data.getIntOr("quarryCell", 0);
        int height = corner.getY() - floor;
        var target = corner.offset(3 + row, 0, 6 + cursor % 4).atY(corner.getY() - cursor / 4);
        if (cursor >= height * 4) {
            if (formStep(corner.offset(3 + row, 0, 7).atY(floor + 1))) {
                data.putInt("quarryRow", row + 1);
                data.putInt("quarryCell", 0);
            }
            return;
        }
        if (!level.isLoaded(target) || level.isOutsideBuildHeight(target)) return;
        var state = level.getBlockState(target);
        if (state.isAir()) {
            next(cursor);
            return;
        }
        if (!natural(state) || state.requiresCorrectToolForDrops() && !pick.isCorrectToolForDrops(state)
            || !dry(target) || !level.getEntitiesOfClass(LivingEntity.class, new AABB(target).expandTowards(0, 1, 0),
                LivingEntity::isAlive).isEmpty()) return;
        if (!Access.beside(worker, data, target, Territory.around(corner))) return;
        Activity.set(data, "mining");
        WorkDisplay.show(worker, pick);
        var removal = new BlockRemoval(worker, data, target, state);
        if (removal.ready("quarryTime", Needs.speed(data), removal.duration(pick))
            && removal.collect(worker.getInventory(), Block.getDrops(state, level, target, null, worker, pick),
                Block.UPDATE_ALL) == BlockRemoval.Result.REMOVED) next(cursor);
    }

    private boolean formStep(BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(Blocks.COBBLESTONE_STAIRS)) return true;
        if (!state.isAir() || !dry(pos)) return false;
        var bag = worker.getInventory();
        if (bag.countItem(Items.COBBLESTONE_STAIRS) == 0) {
            if (!STAIRS.ready(bag)) return true;
            if (Recipe.advance(data, "quarryStairs", 100)) STAIRS.craft(bag);
            return false;
        }
        if (!Territory.around(corner).approachBlock(worker, corner, pos)
            || !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty()) return false;
        Activity.set(data, "quarry_stairs");
        var stock = new Stock(bag);
        return stock.take(Items.COBBLESTONE_STAIRS, 1) && stock.commit(() -> level.getBlockState(pos) == state
            && BlockPlacement.place(worker, data, pos, Blocks.COBBLESTONE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST), Block.UPDATE_ALL, 100));
    }

    private boolean dry(BlockPos pos) {
        if (!level.getFluidState(pos).isEmpty()) return false;
        for (var face : Direction.values()) {
            var adjacent = pos.relative(face);
            if (!level.isLoaded(adjacent) || !level.getFluidState(adjacent).isEmpty()) return false;
        }
        return true;
    }

    private static boolean natural(BlockState state) {
        return !state.hasBlockEntity() && (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
            || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Tags.BlockItems.ORES.block())
            || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) || state.is(Blocks.GRAVEL));
    }

    private void next(int cursor) {
        data.putInt("quarryCell", cursor + 1);
        data.remove("quarryTime");
    }
}
