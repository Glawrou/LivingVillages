package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;

/** Отбирает двор с подходящей почвой и доступным местом для местной породы дерева. */
final class ForestrySite {
    static BlockPos scoutTarget(Villager worker, ServerLevel level, PlotLayout lot, BlockPos source, Wood wood,
                                Groundwork plan) {
        var area = Territory.around(lot.origin());
        var dest = lot.bench();
        if (!area.contains(source) || !area.contains(worker.blockPosition()) || !preparable(level, dest, wood)) return null;
        if (dest.equals(source) || DryRoute.to(worker, level, area, dest) != null) return dest;
        var roots = plan == null ? SiteTrees.roots(level, SiteTrees.Bounds.of(lot), lot.origin(), worker.getUUID()) : plan.trees();
        for (var root : roots) {
            if (area.contains(root) && DryRoute.to(worker, level, area, root) != null) return root;
        }
        return null;
    }

    static int plantingSpots(Villager worker, ServerLevel level, PlotLayout lot, Wood wood, Groundwork plan) {
        var area = Territory.around(lot.origin());
        var plots = Plots.of(level);
        int spots = 0, attempts = 0;
        var improvable = new java.util.ArrayList<BlockPos>();
        for (long packed : Forestry.plantOrder(lot, area, wood)) {
            var column = BlockPos.of(packed);
            if (lot.near(column, 5) || !level.isLoaded(column) || !plots.plantingSpace(column)) continue;
            var seed = Territory.surface(level, column.getX(), column.getZ());
            if (level.getBlockState(seed.below()).is(Blocks.SNOW)) seed = seed.below();
            if (!canPlant(level, plots, lot, seed, wood)) continue;
            if (DryRoute.to(worker, level, area, seed) != null) {
                boolean needsDirt = false;
                for (int x = 0; x < wood.width(); x++)
                    for (int z = 0; z < wood.width(); z++)
                        needsDirt |= !soil(level, seed.offset(x, 0, z), wood);
                if (needsDirt) improvable.add(seed);
                else {
                    plan.protectSeed(seed);
                    if (++spots == 3) break;
                }
            }
            if (++attempts >= 6) break;
        }
        if (spots == 0 && !improvable.isEmpty()) {
            plan.prepareSeed(level, improvable.getFirst(), wood.width());
            return 1;
        }
        return spots;
    }

    static boolean preparable(ServerLevel level, BlockPos pos, Wood wood) {
        return level.isLoaded(pos) && (soil(level, pos, wood) || Groundwork.sand(level.getBlockState(pos.below()))
            || level.getBlockState(pos.below()).is(Blocks.WATER));
    }

    static boolean preservesPlanting(ServerLevel level, Plots plots, PlotLayout lot, Wood wood,
            java.util.function.Predicate<BlockPos> plannedUse) {
        var area = Territory.around(lot.origin());
        for (long packed : Forestry.plantOrder(lot, area, wood)) {
            var column = BlockPos.of(packed);
            if (!level.isLoaded(column) || lot.near(column, 5)) continue;
            var seed = Groundwork.ground(level, column, lot.origin());
            if (plantingFootprint(level, plots, lot, seed, wood, plannedUse)) return true;
        }
        return false;
    }

    private static boolean plantingFootprint(ServerLevel level, Plots plots, PlotLayout lot, BlockPos seed, Wood wood,
            java.util.function.Predicate<BlockPos> plannedUse) {
        for (int x = 0; x < wood.width(); x++) {
            for (int z = 0; z < wood.width(); z++) {
                var pos = seed.offset(x, 0, z);
                if (lot.near(pos, 5) || plannedUse.test(pos) || !plots.plantingSpace(pos)
                    || !preparable(level, pos, wood)) return false;
                if (!canPlantAt(level, pos) && (!level.getBlockState(pos).is(BlockTags.LOGS)
                    || !TreeSurvey.standingTree(level, pos))) return false;
            }
        }
        return true;
    }

    private static boolean canPlantAt(ServerLevel level, BlockPos pos) {
        return Territory.replaceable(level, pos) && openAbove(level, pos) && !FireResponse.nearLava(level, pos);
    }

    static boolean soil(ServerLevel level, BlockPos pos, Wood wood) {
        return level.isLoaded(pos) && !level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.SAND)
            && wood.seed().defaultBlockState().canSurvive(level, pos);
    }

    private static boolean openAbove(ServerLevel level, BlockPos seed) {
        if (level.canSeeSky(seed)) return true;
        // При разведке крона может закрывать небо. Сплошная крыша по-прежнему исключает место.
        for (int dy = 1; dy <= 24; dy++) {
            var p = seed.above(dy);
            var state = level.getBlockState(p);
            if (!state.isAir() && !TreeSurvey.naturalLeaf(state)) return false;
            if (level.canSeeSky(p)) return true;
        }
        return false;
    }

    private static boolean canPlant(ServerLevel level, Plots plots, PlotLayout lot, BlockPos seed, Wood wood) {
        for (int x = 0; x < wood.width(); x++) {
            for (int z = 0; z < wood.width(); z++) {
                var p = seed.offset(x, 0, z);
                if (lot.near(p, 5) || !plots.plantingSpace(p) || !preparable(level, p, wood)
                    || !canPlantAt(level, p)) return false;
            }
        }
        return true;
    }
}
