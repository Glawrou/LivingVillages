package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;

/** Отбирает двор с подходящей почвой и доступным местом для местной породы дерева. */
final class ForestrySite {
    static boolean reachable(Villager worker, ServerLevel level, PlotLayout lot, BlockPos source, Wood wood) {
        var area = Territory.around(lot.origin());
        var dest = lot.bench();
        if (!area.contains(source) || !area.contains(worker.blockPosition()) || !preparable(level, dest, wood)) return false;
        if (dest.equals(source)) return true;
        return (Territory.replaceable(level, dest) || TreeSurvey.standingTree(level, dest))
            && DryRoute.to(worker, level, area, dest) != null;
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
                    || !Territory.replaceable(level, p) || !openAbove(level, p) || FireResponse.nearLava(level, p)) return false;
            }
        }
        return true;
    }
}
