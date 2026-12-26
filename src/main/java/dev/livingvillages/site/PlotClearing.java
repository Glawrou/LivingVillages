package dev.livingvillages.site;

import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.forestry.TreeSearch;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.village.Plots;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;

/// Ведёт рубку на выбранной площадке до регистрации и перед первой стройкой.
public final class PlotClearing {
    /// Состояние текущего шага расчистки площадки.
    public enum Step {
        /// Расчистка продолжается.
        WORKING,
        /// Добыт очередной блок дерева.
        HARVESTED,
        /// Очередь расчистки закончена.
        DONE,
        /// Продолжению мешает препятствие.
        BLOCKED
    }
    static CompoundTag queue(CompoundTag data, PlotLayout lot, Wood wood, long[] roots) {
        var clearing = new CompoundTag();
        clearing.putLong("plot", lot.origin().asLong());
        clearing.putInt("rotation", lot.turn());
        clearing.putString("wood", wood.type());
        clearing.putLongArray("roots", roots);
        data.put("clearing", clearing);
        return clearing;
    }

    /// Продолжает подготовку закреплённого участка перед началом строительства.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @return true, если расчистка занимает текущий такт.
    public static boolean onPlot(Villager worker, ServerLevel level, CompoundTag data) {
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
        return switch (advanceRoots(worker, level, data, clearing, area, forest, registered ? worker.getUUID() : null)) {
            case BLOCKED -> cancel(forest, data);
            case DONE -> registered || DryRoute.approach(worker, level, Territory.around(source), source);
            case WORKING, HARVESTED -> false;
        };
    }

    /// Продвигает очередь рубки деревьев на площадке.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @param clearing Сохраняемая очередь расчистки.
    /// @param area Рабочая зона, ограничивающая подход.
    /// @param forest Исполнитель лесных работ.
    /// @param clearingOwner Идентификатор владельца расчистки.
    /// @return Состояние рубки, завершения или блокировки.
    public static Step advanceRoots(Villager worker, ServerLevel level, CompoundTag data, CompoundTag clearing,
                             Territory area, Forestry forest, UUID clearingOwner) {
        var plots = Plots.of(level);
        if (data.contains("tree")) {
            boolean harvested = forest.harvest(Needs.speed(data), false);
            if (data.getBooleanOr("full", false)) return Step.BLOCKED;
            return harvested ? Step.HARVESTED : Step.WORKING;
        }
        var roots = clearing.getLongArray("roots").orElseThrow();
        int index = clearing.getIntOr("index", 0);
        if (index >= roots.length) return Step.DONE;
        var root = plots.survey(worker.getUUID()) == null && !clearing.contains("tries")
            ? nearest(worker, clearing, roots, index) : BlockPos.of(roots[index]);
        if (!area.contains(root) || !level.isLoaded(root) || !plots.allowsHarvest(root, clearingOwner)) return Step.BLOCKED;
        if (!level.getBlockState(root).is(BlockTags.LOGS)) {
            clearing.putInt("index", index + 1);
            clearing.remove("tries");
            return Step.WORKING;
        }
        var owner = worker.getUUID();
        var survey = plots.survey(owner);
        if (survey == null) {
            if (clearing.getIntOr("tries", 0) >= 2 || !TreeSurvey.standingTree(level, root))
                return Step.BLOCKED;
            survey = new TreeSurvey(level, root, area, false, clearingOwner);
            plots.survey(owner, survey);
        }
        if (!survey.step(level)) return Step.WORKING;
        plots.finishSurvey(owner);
        if (clearing.contains("branch") && !survey.includes(BlockPos.of(clearing.getLongOr("branch", 0))))
            return Step.BLOCKED;
        if (!survey.reserve(level, owner, data)) return Step.BLOCKED;
        clearing.putInt("tries", clearing.getIntOr("tries", 0) + 1);
        return Step.WORKING;
    }

    private static boolean cancel(Forestry forest, CompoundTag data) {
        forest.clearTree(false);
        data.remove("clearing");
        return false;
    }
}
