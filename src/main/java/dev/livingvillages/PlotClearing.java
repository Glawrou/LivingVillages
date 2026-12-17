package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;

/** Расчищает только выбранную площадку до её регистрации. Обычные запреты на рубку остаются в силе. */
final class PlotClearing {
    static boolean advance(Villager worker, ServerLevel level, CompoundTag data, CompoundTag clearing, BlockPos source) {
        var lot = PlotLayout.of(clearing);
        var area = Territory.around(lot.origin());
        var forest = new Forestry(worker, level, data, area, Wood.of(clearing));
        var plots = Plots.of(level);
        if (!plots.available(worker.getUUID(), lot)) return cancel(forest, data);
        if (data.contains("tree")) {
            forest.harvest(Needs.speed(data), false);
            if (data.getBooleanOr("full", false)) return cancel(forest, data);
            return false;
        }
        var roots = clearing.getLongArray("roots").orElseThrow();
        int index = clearing.getIntOr("index", 0);
        if (index >= roots.length) return DryRoute.approach(worker, level, Territory.around(source), source);
        var root = BlockPos.of(roots[index]);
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
            survey = new TreeSurvey(level, root, area, false);
            plots.survey(owner, survey);
        }
        if (!survey.step(level)) return false;
        plots.finishSurvey(owner);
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
