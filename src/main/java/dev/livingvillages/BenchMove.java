package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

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
        if (!level.isLoaded(target) || !DryRoute.approach(worker, level, area, target)) {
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
                && !ForestrySite.soil(level, dest, new Wood(data.getStringOr("wood", "oak"))))) {
            data.putString("blocked", "bench site blocked");
            if (level.isLoaded(dest)) SiteSurvey.reconsider(worker, level, data);
            data.remove("benchTicks");
            return;
        }
        Activity.set(data, carrying ? "placing_bench" : "breaking_bench");
        int ticks = data.getIntOr("benchTicks", 0) + 1;
        data.putInt("benchTicks", ticks);
        if (!carrying && ticks % 5 == 1) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        if (ticks < (carrying ? 10 : 20)) return;
        data.remove("benchTicks");
        if (!carrying) {
            var route = DryRoute.to(worker, level, area, dest);
            if (route == null) {
                data.putString("blocked", "no dry path");
                SiteSurvey.reconsider(worker, level, data);
                return;
            }
            var state = level.getBlockState(source);
            if (!level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState())) return;
            WorkAction.broken(worker, data, source, state);
            worker.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
            data.putBoolean("carryingBench", true);
            data.remove("blocked");
            WorkDisplay.show(worker, new ItemStack(Blocks.CRAFTING_TABLE));
            worker.getNavigation().moveTo(route, Territory.speed(1));
            return;
        }
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(dest), LivingEntity::isAlive).isEmpty()) return;
        var table = Blocks.CRAFTING_TABLE.defaultBlockState();
        if (!level.setBlockAndUpdate(dest, table)) return;
        data.remove("benchTarget");
        data.remove("carryingBench");
        data.remove("surveyResume");
        data.remove("blocked");
        new HouseSites(level, worker, data).bind(dest);
        WorkDisplay.show(worker, ItemStack.EMPTY);
        worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        level.playSound(null, dest, table.getSoundType(level, dest, worker).getPlaceSound(), SoundSource.BLOCKS, 1, .8f);
    }
}
