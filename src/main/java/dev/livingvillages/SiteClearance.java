package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Освобождает место стройки, не затрагивая приручённых или уже привязанных животных. */
final class SiteClearance {
    static boolean clearGrass(Villager worker, CompoundTag data, BlockPos origin) {
        var level = (ServerLevel)worker.level();
        int side = PlotLayout.SIZE;
        for (int i = data.getIntOr("grassIndex", 0); i < side * side; i++) {
            var pos = origin.offset(i % side, 0, i / side);
            if (!level.isLoaded(pos)) return false;
            var state = level.getBlockState(pos);
            if (state.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS)
                || state.is(net.minecraft.world.level.block.Blocks.TALL_GRASS)
                || state.is(net.minecraft.world.level.block.Blocks.FERN)
                || state.is(net.minecraft.world.level.block.Blocks.LARGE_FERN)) {
                data.putInt("grassIndex", i);
                return clear(worker, data, pos) && level.getBlockState(pos).isAir();
            }
        }
        data.putInt("grassIndex", side * side);
        return true;
    }

    static boolean vegetation(BlockState state) {
        return state.getFluidState().isEmpty() && (state.canBeReplaced() || state.is(BlockTags.FLOWERS)
            || state.is(net.minecraft.world.level.block.Blocks.WILDFLOWERS)
            || TreeSurvey.naturalLeaf(state));
    }

    static boolean clear(Villager worker, CompoundTag data, BlockPos pos) {
        var level = (ServerLevel)worker.level();
        var animals = level.getEntitiesOfClass(Animal.class, new AABB(pos), Animal::isAlive);
        if (!animals.isEmpty()) {
            var animal = animals.getFirst();
            Activity.set(data, "moving_animals");
            if (data.getBooleanOr("replay", false) || animal.isLeashed() || animal.isPassenger()
                || animal.isVehicle() || animal instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()) return false;
            var lot = PlotLayout.of(data);
            if (!Territory.around(lot.origin()).approach(worker, animal.blockPosition(), 1)) return false;
            if (!animal.canHaveALeashAttachedTo(worker)) return false;
            for (int i = 0; i < 9; i++) {
                var target = lot.at((4 + i) % 9, 0, -6);
                if (!level.isLoaded(target)) continue;
                target = Territory.surface(level, target.getX(), target.getZ());
                if (!Access.stand(level, target) || Plots.of(level).protectedAt(target)) continue;
                var path = worker.getNavigation().createPath(target, 0);
                if (path == null || !path.canReach()) continue;
                animal.setLeashedTo(worker, true);
                data.putString("leading", animal.getStringUUID());
                data.putLong("leadTo", target.asLong());
                data.putLong("leadEnd", level.getGameTime() + 600);
                return false;
            }
            return false;
        }
        var state = level.getBlockState(pos);
        if (state.isAir() || !vegetation(state)) return true;
        if (!Territory.around(PlotLayout.of(data).origin()).approachBlock(worker, PlotLayout.of(data).origin(), pos)) return false;
        removeVegetation(worker, data, pos, state);
        return false;
    }

    static void removeVegetation(Villager worker, CompoundTag data, BlockPos pos, BlockState state) {
        WorkAction.look(worker, data, pos);
        new BlockRemoval(worker, data, pos, state).remove(net.minecraft.world.level.block.Block.UPDATE_ALL);
    }

    static boolean lead(Villager worker, ServerLevel level, CompoundTag data, boolean cancel) {
        if (!data.contains("leading")) return false;
        var entity = level.getEntity(java.util.UUID.fromString(data.getStringOr("leading", "")));
        if (entity instanceof Animal animal && animal.getLeashHolder() == worker) {
            var lot = PlotLayout.of(data);
            if (!cancel && lot.contains(animal.blockPosition()) && level.getGameTime() < data.getLongOr("leadEnd", 0)) {
                Activity.set(data, "moving_animals");
                WorkDisplay.show(worker, new ItemStack(Items.LEAD));
                var target = BlockPos.of(data.getLongOr("leadTo", 0));
                if (worker.distanceToSqr(animal) > 36) worker.getNavigation().stop();
                else if (worker.tickCount % 10 == 0 || worker.getNavigation().isDone())
                    worker.getNavigation().moveTo(target.getX() + .5, target.getY(), target.getZ() + .5, Territory.speed(1));
                if (worker.tickCount % 10 == 0) animal.getNavigation().moveTo(worker, 1);
                return true;
            }
            animal.removeLeash();
        }
        data.remove("leading");
        data.remove("leadTo");
        data.remove("leadEnd");
        return false;
    }
}
