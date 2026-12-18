package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;

/** Переносит один рабочий блок. Между разборкой и установкой груз хранится в данных жителя. */
final class BenchMove {
    static boolean request(CompoundTag data, BlockPos destination) {
        if (data.getLongOr("bench", Long.MIN_VALUE) == destination.asLong()) return true;
        data.putLong("benchTarget", destination.asLong());
        return false;
    }

    static void advance(Villager worker, ServerLevel level, CompoundTag data) {
        var source = BlockPos.of(data.getLongOr("bench", 0));
        var dest = BlockPos.of(data.getLongOr("benchTarget", 0));
        var area = Territory.around(PlotLayout.of(data).origin());
        boolean carrying = data.contains("carryingBench");
        var target = carrying ? dest : source;
        Activity.set(data, carrying ? "carrying_bench" : "walking");
        if (carrying) WorkDisplay.show(worker, new ItemStack(Blocks.CRAFTING_TABLE));
        if (!level.isLoaded(target) || !level.isLoaded(dest)) return;
        if (carrying && HomeEntry.enter(worker, data, dest, 1)) return;
        if (!DryRoute.approach(worker, level, area, target)) {
            data.remove("benchTicks");
            return;
        }
        WorkAction.look(worker, data, target);
        if (!carrying && !level.getBlockState(source).is(Blocks.CRAFTING_TABLE)) {
            data.remove("surveyResume");
            data.remove("benchTarget");
            data.remove("benchTicks");
            return;
        }
        if (!Territory.replaceable(level, dest) || !level.getFluidState(dest.below()).isEmpty()
            || (dest.equals(PlotLayout.of(data).bench())
                && !ForestrySite.soil(level, dest, Wood.of(data)))) {
            data.putString("blocked", "bench site blocked");
            if (level.isLoaded(dest)) SiteSurvey.reconsider(worker, level, data);
            data.remove("benchTicks");
            return;
        }
        if (carrying) {
            if (BlockPlacement.station(worker, data, dest, Blocks.CRAFTING_TABLE.defaultBlockState(), 100)) {
                data.remove("benchTarget");
                data.remove("carryingBench");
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
        worker.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
        data.putBoolean("carryingBench", true);
        data.remove("blocked");
        WorkDisplay.show(worker, new ItemStack(Blocks.CRAFTING_TABLE));
        if (route != null) worker.getNavigation().moveTo(route, Territory.speed(1));
    }
}
