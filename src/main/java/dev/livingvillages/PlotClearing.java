package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;

/** Ведёт рубку на выбранной площадке до регистрации и перед первой стройкой. */
final class PlotClearing {
    static CompoundTag queue(CompoundTag data, PlotLayout lot, Wood wood, long[] roots) {
        var clearing = new CompoundTag();
        clearing.putLong("plot", lot.origin().asLong());
        clearing.putInt("rotation", lot.turn());
        clearing.putString("wood", wood.type());
        clearing.putLongArray("roots", roots);
        data.put("clearing", clearing);
        return clearing;
    }

    static boolean onPlot(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.getIntOr("tier", 0) != 0 || data.contains("building")) return false;
        var lot = PlotLayout.of(data);
        if (!data.contains("clearing")) {
            long now = level.getGameTime();
            if (now < data.getLongOr("siteCheck", 0) || data.contains("tree")
                || data.getBooleanOr("full", false)) return false;
            data.putLong("siteCheck", now + 200);
            if (!Plots.of(level).owns(worker.getUUID(), lot.origin())
                || !SiteTrees.queueNearest(worker, level, data, lot)) return false;
            Plots.of(level).release(worker.getUUID());
            TreeSearch.reset(data);
        }
        if (advance(worker, level, data, data.getCompoundOrEmpty("clearing"), lot.origin())) {
            data.remove("clearing");
            data.remove("siteCheck");
        }
        return true;
    }

    private static BlockPos nearest(Villager worker, CompoundTag job, long[] roots, int index) {
        int best = index;
        double distance = Double.MAX_VALUE;
        for (int i = index; i < roots.length; i++) {
            double d = BlockPos.of(roots[i]).distToCenterSqr(worker.position());
            if (d < distance) {
                best = i;
                distance = d;
            }
        }
        if (best != index) {
            long swap = roots[index];
            roots[index] = roots[best];
            roots[best] = swap;
            job.putLongArray("roots", roots);
        }
        return BlockPos.of(roots[index]);
    }

    static boolean advance(Villager worker, ServerLevel level, CompoundTag data, CompoundTag clearing, BlockPos source) {
        var lot = PlotLayout.of(clearing);
        var area = Territory.around(lot.origin());
        var forest = new Forestry(worker, level, data, area, Wood.of(clearing));
        var plots = Plots.of(level);
        boolean registered = data.contains("plot");
        boolean permitted = registered ? lot.equals(PlotLayout.of(data)) && plots.owns(worker.getUUID(), lot.origin())
            : plots.available(worker.getUUID(), lot);
        if (!permitted) return cancel(forest, data);
        if (data.contains("tree")) {
            forest.harvest(Needs.speed(data), false);
            if (data.getBooleanOr("full", false)) return cancel(forest, data);
            return false;
        }
        var roots = clearing.getLongArray("roots").orElseThrow();
        int index = clearing.getIntOr("index", 0);
        if (index >= roots.length) return registered || DryRoute.approach(worker, level, Territory.around(source), source);
        var root = plots.survey(worker.getUUID()) == null && !clearing.contains("tries")
            ? nearest(worker, clearing, roots, index) : BlockPos.of(roots[index]);
        if (!area.contains(root) || !level.isLoaded(root)) return cancel(forest, data);
        if (!level.getBlockState(root).is(BlockTags.LOGS)) {
            clearing.putInt("index", index + 1);
            clearing.remove("tries");
            return false;
        }
        var owner = worker.getUUID();
        var survey = plots.survey(owner);
        if (survey == null) {
            if (clearing.getIntOr("tries", 0) >= 2 || !TreeSurvey.standingTree(level, root))
                return cancel(forest, data);
            survey = new TreeSurvey(level, root, area, false, registered ? owner : null);
            plots.survey(owner, survey);
        }
        if (!survey.step(level)) return false;
        plots.finishSurvey(owner);
        if (clearing.contains("branch") && !survey.includes(BlockPos.of(clearing.getLongOr("branch", 0))))
            return cancel(forest, data);
        if (!survey.reserve(level, owner, data)) return cancel(forest, data);
        clearing.putInt("tries", clearing.getIntOr("tries", 0) + 1);
        return false;
    }

    private static boolean cancel(Forestry forest, CompoundTag data) {
        forest.clearTree(false);
        data.remove("clearing");
        return false;
    }
}
