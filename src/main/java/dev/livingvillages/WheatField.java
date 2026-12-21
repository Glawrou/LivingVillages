package dev.livingvillages;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Ухаживает за орошаемым полем в одном закреплённом чанке. */
record WheatField(Villager worker, ServerLevel level, CompoundTag data, BlockPos corner) {
    private static final int WIDTH = 9;
    private static final int CELLS = WIDTH * WIDTH;

    static boolean suitable(ServerLevel level, BlockPos corner) {
        for (int z = 3; z < 3 + WIDTH; z++) {
            for (int x = 3; x < 3 + WIDTH; x++) {
                var pos = corner.offset(x, 0, z);
                if (!level.isLoaded(pos) || !level.getBlockState(pos).getFluidState().isEmpty()
                    || Math.abs(Territory.surface(level, pos.getX(), pos.getZ()).getY() - pos.getY()) > 1
                    || !Groundwork.dirtLike(level.getBlockState(pos.below(2)))) return false;
            }
        }
        return true;
    }

    void advance() {
        int index = Math.floorMod(data.getIntOr("fieldCell", CELLS / 2), CELLS);
        var soil = corner.offset(3 + index % WIDTH, -1, 3 + index / WIDTH);
        var area = Territory.around(corner);
        var crop = soil.above();
        if (!level.isLoaded(soil)) return;
        if (index == CELLS / 2) {
            if (water(area, soil)) next(index);
            return;
        }
        if (soil.distManhattan(corner.offset(7, -1, 7)) == 1) {
            next(index);
            return;
        }
        var top = level.getBlockState(crop);
        var ground = level.getBlockState(soil);
        if (top.is(Blocks.WHEAT)) {
            if (((CropBlock)Blocks.WHEAT).isMaxAge(top) && area.approachBlock(worker, corner, crop)) {
                Activity.set(data, "harvesting_wheat");
                var removal = new BlockRemoval(worker, data, crop, top);
                if (removal.ready("fieldWork", 100, 1000)
                    && removal.excavate(worker.getInventory(), Block.UPDATE_ALL) == BlockRemoval.Result.REMOVED) next(index);
            } else if (!((CropBlock)Blocks.WHEAT).isMaxAge(top) || data.contains("unreachable")) next(index);
            return;
        }
        if (!top.isAir()) {
            if (!soil(top) || !level.getBlockState(crop.above()).isAir() || !soil(ground)) next(index);
            else if (area.approachBlock(worker, corner, crop)) {
                var removal = new BlockRemoval(worker, data, crop, top);
                if (removal.ready("fieldWork", 100, 1000)
                    && removal.excavate(worker.getInventory(), Block.UPDATE_ALL) == BlockRemoval.Result.REMOVED)
                    data.remove("fieldWork");
            } else if (data.contains("unreachable")) next(index);
            return;
        }
        if (ground.isAir() && soil(level.getBlockState(soil.below()))) {
            fill(area, soil, ground, index);
            return;
        }
        if (!ground.is(Blocks.FARMLAND) && !soil(ground)) {
            next(index);
            return;
        }
        if (!area.approachBlock(worker, corner, soil)) {
            if (data.contains("unreachable")) next(index);
            return;
        }
        if (!ground.is(Blocks.FARMLAND)) {
            Activity.set(data, "tilling");
            place(soil, ground, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
            return;
        }
        var inventory = worker.getInventory();
        if (inventory.countItem(Items.WHEAT_SEEDS) == 0) starterSeed();
        var stock = new Stock(inventory);
        if (!stock.take(Items.WHEAT_SEEDS, 1)) {
            next(index);
            return;
        }
        Activity.set(data, "sowing_wheat");
        if (stock.commit(() -> place(crop, top, Blocks.WHEAT.defaultBlockState()))) next(index);
    }

    private void starterSeed() {
        if (level.getGameTime() < data.getLongOr("fieldSeedAfter", 0)) return;
        for (int z = 3; z < 3 + WIDTH; z++) {
            for (int x = 3; x < 3 + WIDTH; x++) {
                if (level.getBlockState(corner.offset(x, 0, z)).is(Blocks.WHEAT)) {
                    data.putLong("fieldSeedAfter", level.getGameTime() + 200);
                    return;
                }
            }
        }
        var stock = new Stock(worker.getInventory());
        if (stock.add(List.of(new ItemStack(Items.WHEAT_SEEDS)))) stock.commit();
        data.putLong("fieldSeedAfter", level.getGameTime() + 200);
    }

    private void fill(Territory area, BlockPos pos, BlockState expected, int index) {
        if (!area.approachBlock(worker, corner, pos)) {
            if (data.contains("unreachable")) next(index);
            return;
        }
        var stock = new Stock(worker.getInventory());
        if (!stock.take(Items.DIRT, 1)) next(index);
        else stock.commit(() -> place(pos, expected, Blocks.DIRT.defaultBlockState()));
    }

    private boolean water(Territory area, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(Blocks.WATER)) return true;
        if (!soil(state) || !level.getBlockState(pos.above()).isAir()) return true;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return true;
        for (var face : Direction.Plane.HORIZONTAL) {
            var adjacent = pos.relative(face);
            if (!level.getBlockState(adjacent).isFaceSturdy(level, adjacent, face.getOpposite())) return true;
        }
        return area.approachBlock(worker, corner, pos) ? place(pos, state, Blocks.WATER.defaultBlockState())
            : data.contains("unreachable");
    }

    private boolean place(BlockPos pos, BlockState expected, BlockState target) {
        return level.getBlockState(pos) == expected
            && BlockPlacement.place(worker, data, pos, target, Block.UPDATE_ALL, 100);
    }

    private static boolean soil(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK);
    }

    private void next(int index) {
        data.putInt("fieldCell", (index + 1) % CELLS);
        data.remove("fieldWork");
    }
}
