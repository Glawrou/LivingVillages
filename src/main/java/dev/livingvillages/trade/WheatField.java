package dev.livingvillages.trade;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.Stock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/// Ухаживает за одной орошаемой грядкой.
/// @param worker Житель, выполняющий работу.
/// @param level Серверное измерение.
/// @param data Сохраняемое состояние жителя.
/// @param corner Начало рабочей области в блоках мира.
/// @param progress Сохраняемый прогресс обработки надела.
public record WheatField(Villager worker, ServerLevel level, CompoundTag data, BlockPos corner, CompoundTag progress) {
    /// Номинальная ширина пшеничного поля в блоках.
    public static final int WIDTH = 9;
    private static final int CELLS = WIDTH * WIDTH;

    static boolean suitable(ServerLevel level, BlockPos corner) {
        for (int z = 0; z < WIDTH; z++) {
            for (int x = 0; x < WIDTH; x++) {
                var pos = corner.offset(x, 0, z);
                int delta = Math.abs(TerrainSurface.above(level, pos.getX(), pos.getZ()).getY() - pos.getY());
                int centerDistance = Math.abs(x - WIDTH / 2) + Math.abs(z - WIDTH / 2);
                if (!level.isLoaded(pos) || !level.getBlockState(pos).getFluidState().isEmpty()
                    || delta > (centerDistance <= 1 ? 0 : 1)
                    || !Groundwork.dirtLike(level.getBlockState(pos.below(2)))) return false;
            }
        }
        return true;
    }

    boolean advance() {
        int index = Math.floorMod(progress.getIntOr("cell", CELLS / 2), CELLS);
        advance(index);
        return index == CELLS / 2 - 1 && progress.getIntOr("cell", index) == CELLS / 2;
    }

    private void advance(int index) {
        var soil = corner.offset(index % WIDTH, -1, index / WIDTH);
        var center = corner.offset(WIDTH / 2, 0, WIDTH / 2);
        var area = Territory.around(center);
        var crop = soil.above();
        if (!level.isLoaded(soil)) return;
        if (index == CELLS / 2) {
            if (water(area, soil)) next(index);
            return;
        }
        if (soil.distManhattan(center.below()) == 1) {
            next(index);
            return;
        }
        var top = level.getBlockState(crop);
        var ground = level.getBlockState(soil);
        if (top.is(Blocks.WHEAT)) {
            if (((CropBlock)Blocks.WHEAT).isMaxAge(top) && Access.reach(worker, data, crop, area, 1)) {
                Activity.set(data, "harvesting_wheat");
                var removal = new BlockRemoval(worker, data, crop, top);
                if (removal.ready("fieldWork", Needs.speed(data), 1000)
                    && removal.collect(worker.getInventory(), Block.getDrops(top, level, crop, null).stream()
                        .filter(stack -> stack.is(Items.WHEAT)).toList(), Block.UPDATE_ALL) == BlockRemoval.Result.REMOVED)
                    data.remove("fieldWork");
            } else if (!((CropBlock)Blocks.WHEAT).isMaxAge(top) || data.contains("unreachable")) next(index);
            return;
        }
        if (!top.isAir()) {
            if (!(soil(top) || TerrainSurface.replaceable(level, crop)) || !level.getBlockState(crop.above()).isAir()
                || !(soil(ground) || ground.is(Blocks.FARMLAND))) next(index);
            else if (Access.reach(worker, data, crop, area, 1)) {
                var removal = new BlockRemoval(worker, data, crop, top);
                if (removal.ready("fieldWork", Needs.speed(data), 1000)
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
        if (!Access.reach(worker, data, soil, area, 1)) {
            if (data.contains("unreachable")) next(index);
            return;
        }
        if (!ground.is(Blocks.FARMLAND)) {
            if (Equipment.HandTool.HOE.rank(worker.getInventory()) < 0) return;
            Activity.set(data, "tilling");
            place(soil, ground, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
            return;
        }
        Activity.set(data, "sowing_wheat");
        if (place(crop, top, Blocks.WHEAT.defaultBlockState())) next(index);
    }

    private void fill(Territory area, BlockPos pos, BlockState expected, int index) {
        if (!Access.reach(worker, data, pos, area, 1)) {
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
        return Access.reach(worker, data, pos, area, 1) ? place(pos, state, Blocks.WATER.defaultBlockState())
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
        progress.putInt("cell", (index + 1) % CELLS);
        data.remove("fieldWork");
    }
}
