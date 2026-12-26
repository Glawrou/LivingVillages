package dev.livingvillages.trade;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

/// Ставит ограду вокруг грядок короткими секциями с открытыми проходами.
record WheatFence(Villager worker, ServerLevel level, CompoundTag data, BlockPos field, CompoundTag progress) {
    private static final int SIDE = WheatField.WIDTH + 1;
    private static final int PERIMETER = 4 * SIDE;

    boolean advance() {
        var fence = Wood.of(data).block("fence");
        var bag = worker.getInventory();
        if (progress.getBooleanOr("fenceComplete", false) || bag.countItem(fence.asItem()) == 0
            || level.getGameTime() < progress.getLongOr("fenceRetry", 0)) return false;
        int index = progress.getIntOr("fenceCell", 0);
        if (index >= PERIMETER) {
            if (progress.getBooleanOr("fenceDeferred", false)) {
                progress.putLong("fenceRetry", level.getGameTime() + 200);
                progress.remove("fenceDeferred");
                progress.remove("fenceCell");
            } else progress.putBoolean("fenceComplete", true);
            return false;
        }
        int offset = index % SIDE;
        if (offset == 3 || offset == 7) {
            next(index);
            return false;
        }
        var edge = field.offset(-1, 0, -1);
        var column = switch (index / SIDE) {
            case 0 -> edge.offset(offset, 0, 0);
            case 1 -> edge.offset(SIDE, 0, offset);
            case 2 -> edge.offset(SIDE - offset, 0, SIDE);
            default -> edge.offset(0, 0, SIDE - offset);
        };
        var plots = Plots.of(level);
        if (plots.hasHouseIn(column.getX(), column.getZ(), column.getX(), column.getZ())
            || plots.tradePlots().houseOwner(column) != null || plots.villages().roads().near(column, 0)) {
            next(index);
            return false;
        }
        // Высотная карта видит уже поставленную ограду как верхнюю поверхность.
        var pos = TerrainSurface.above(level, column.getX(), column.getZ());
        if (level.getBlockState(pos.below()).is(BlockTags.FENCES)) {
            next(index);
            return false;
        }
        if (Math.abs(field.getY() - pos.getY()) > 1 || !TerrainSurface.replaceable(level, pos) || !Access.supported(level, pos)) {
            next(index);
            return false;
        }
        var area = Territory.around(field.offset(WheatField.WIDTH / 2, 0, WheatField.WIDTH / 2));
        var space = new AABB(pos);
        if (worker.getBoundingBox().intersects(space)) {
            DryRoute.approach(worker, level, area, pos, space);
            return true;
        }
        boolean occupied = !level.getEntitiesOfClass(LivingEntity.class, space, LivingEntity::isAlive).isEmpty();
        if (occupied || !Access.reach(worker, data, pos, area, 1)) {
            if (!occupied && data.getLongOr("unreachable", Long.MIN_VALUE) != pos.asLong()) return true;
            progress.putBoolean("fenceDeferred", true);
            next(index);
            return false;
        }
        var stock = new Stock(bag);
        var context = new DirectionalPlaceContext(level, pos, Direction.fromYRot(worker.yBodyRot), new ItemStack(fence), Direction.UP);
        var state = fence.getStateForPlacement(context);
        if (state == null) {
            next(index);
            return false;
        }
        if (stock.take(fence, 1) && stock.commit(() -> TerrainSurface.replaceable(level, pos)
            && BlockPlacement.place(worker, data, pos, state, Block.UPDATE_ALL, 100))) next(index);
        return true;
    }

    private void next(int index) {
        progress.putInt("fenceCell", index + 1);
    }
}
