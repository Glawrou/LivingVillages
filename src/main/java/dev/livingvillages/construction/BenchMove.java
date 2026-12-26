package dev.livingvillages.construction;

import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.site.ForestrySite;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.SiteSurvey;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.workstation.Workstations;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/// Переносит один рабочий блок. Между разборкой и установкой груз хранится в данных жителя.
public final class BenchMove {
    /// Решает, нужно ли перенести верстак на новый участок перед строительством.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние лесоруба.
    /// @param plot Начало участка, используемое при отсутствии сохранённой позиции верстака.
    /// @return true, если строительство может продолжиться без новой заявки на перенос.
    public static boolean prepare(ServerLevel level, CompoundTag data, BlockPos plot) {
        if (data.getIntOr("tier", 0) > 0 || data.contains("building") || data.contains("moving")) return true;
        var bench = BlockPos.of(data.getLongOr("bench", plot.asLong()));
        var dest = PlotLayout.of(data).bench();
        if (bench.equals(dest)) return true;
        if (!level.isLoaded(bench)) return false;
        if (!Workstations.lumberjack(level.getBlockState(bench))) {
            data.remove("surveyResume");
            return true;
        }
        return request(data, dest);
    }

    /// Сохраняет целевую позицию нового верстака.
    /// @param data Состояние жителя.
    /// @param destination Целевая позиция верстака в блоках мира.
    /// @return true, если верстак уже находится в целевой позиции.
    public static boolean request(CompoundTag data, BlockPos destination) {
        if (data.getLongOr("bench", Long.MIN_VALUE) == destination.asLong()) return true;
        data.putLong("benchTarget", destination.asLong());
        return false;
    }

    /// Продолжает перенос верстака и сохраняет промежуточный груз у жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    public static void advance(Villager worker, ServerLevel level, CompoundTag data) {
        var source = BlockPos.of(data.getLongOr("bench", 0));
        var dest = BlockPos.of(data.getLongOr("benchTarget", 0));
        var area = Territory.around(PlotLayout.of(data).origin());
        boolean carrying = data.contains("carryingBench");
        var target = carrying ? dest : source;
        Activity.set(data, carrying ? "carrying_bench" : "walking");
        if (carrying) WorkDisplay.show(worker, new ItemStack(Workstations.lumberjack(data)));
        if (!level.isLoaded(target) || !level.isLoaded(dest)) return;
        if (carrying && HomeEntry.enter(worker, data, dest, 1)) return;
        if (!DryRoute.approach(worker, level, area, target)) {
            data.remove("benchTicks");
            return;
        }
        WorkAction.look(worker, data, target);
        if (!carrying && !Workstations.lumberjack(level.getBlockState(source))) {
            data.remove("surveyResume");
            data.remove("benchTarget");
            data.remove("benchTicks");
            return;
        }
        if (!TerrainSurface.replaceable(level, dest) || !level.getFluidState(dest.below()).isEmpty()
            || (dest.equals(PlotLayout.of(data).bench())
                && !ForestrySite.soil(level, dest, Wood.of(data)))) {
            data.putString("blocked", "bench site blocked");
            if (level.isLoaded(dest)) SiteSurvey.reconsider(worker, level, data);
            data.remove("benchTicks");
            return;
        }
        if (carrying) {
            var state = Workstations.lumberjack(data).defaultBlockState();
            if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
                state = state.setValue(HorizontalDirectionalBlock.FACING,
                    net.minecraft.core.Direction.from2DDataValue(data.getIntOr("benchFacing", 2)));
            }
            if (BlockPlacement.station(worker, data, dest, state, 100)) {
                data.remove("benchTarget");
                data.remove("carryingBench");
                data.remove("benchFacing");
                data.remove("surveyResume");
            }
            return;
        }
        int ticks = Math.min(20, data.getIntOr("benchTicks", 0) + 1);
        Activity.set(data, ticks < 20 ? "breaking_bench" : "waiting_path");
        data.putInt("benchTicks", ticks);
        if (ticks % 5 == 1) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        if (ticks < 20) return;
        if (data.getLongOr("benchRetry", 0) > level.getGameTime()) return;
        var route = DryRoute.to(worker, level, area, dest);
        // При установке внутри готового дома путь разбит на подход к двери и проход к рабочему месту.
        if (route == null && !data.contains("building")) {
            data.putString("blocked", "no dry path");
            data.putLong("benchRetry", level.getGameTime() + 20);
            SiteSurvey.reconsider(worker, level, data);
            return;
        }
        data.remove("benchRetry");
        data.remove("benchTicks");
        var state = level.getBlockState(source);
        if (!new BlockRemoval(worker, data, source, state).remove(net.minecraft.world.level.block.Block.UPDATE_ALL)) return;
        Workstations.remember(data, state);
        if (state.hasProperty(HorizontalDirectionalBlock.FACING))
            data.putInt("benchFacing", state.getValue(HorizontalDirectionalBlock.FACING).get2DDataValue());
        worker.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
        data.putBoolean("carryingBench", true);
        data.remove("blocked");
        WorkDisplay.show(worker, new ItemStack(state.getBlock()));
        if (route != null) worker.getNavigation().moveTo(route, Territory.speed(1));
    }
}
