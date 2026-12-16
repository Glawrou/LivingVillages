package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/** Подготавливает ровное основание из грунта, добытого на том же участке. */
final class Groundwork {
    private static final int MAX_EDITS = 48;
    private final List<BlockPos> cuts = new ArrayList<>();
    private final List<BlockPos> fills = new ArrayList<>();

    private static boolean soil(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK);
    }

    static Groundwork inspect(ServerLevel level, BlockPos plot, BlockPos bench, int available) {
        return inspect(level, new PlotLayout(plot, 0), bench, available);
    }

    static Groundwork inspect(ServerLevel level, PlotLayout layout, BlockPos bench, int available) {
        var plan = new Groundwork();
        for (int x = 0; x < PlotLayout.SIZE; x++) {
            for (int z = -1; z < PlotLayout.SIZE + PlotLayout.CELL; z++) {
                var p = layout.at(x, 0, z);
                var top = level.getBlockState(p);
                var below = level.getBlockState(p.below());
                if (!level.getFluidState(p).isEmpty() || !level.getFluidState(p.below()).isEmpty()
                    || !SiteClearance.vegetation(level.getBlockState(p.above()))) return null;
                if (p.equals(bench) && below.isSolidRender()) continue;
                if (z == -1) {
                    if (!SiteClearance.vegetation(top) || !below.isSolidRender()) return null;
                    continue;
                }
                if (!SiteClearance.vegetation(top)) {
                    if (!soil(top) || !below.isSolidRender()) return null;
                    plan.cuts.add(p);
                } else if (!below.isSolidRender()) {
                    if (!below.isAir() || !level.getBlockState(p.below(2)).isSolidRender()) return null;
                    plan.fills.add(p.below());
                }
                if (plan.cost() > MAX_EDITS) return null;
            }
        }
        if (FireResponse.nearLava(level, layout.bench())) return null;
        return plan.fills.size() <= plan.cuts.size() + available ? plan : null;
    }

    int cost() {
        return cuts.size() + fills.size();
    }

    void save(CompoundTag data) {
        if (cost() == 0) return;
        var jobs = new long[cost()];
        int index = 0;
        for (var pos : cuts) jobs[index++] = pos.asLong();
        for (var pos : fills) jobs[index++] = pos.asLong();
        data.putLongArray("grade", jobs);
        data.putInt("cutCount", cuts.size());
        data.putInt("earthIndex", 0);
        data.putString("task", "grade");
    }

    static void advance(Villager worker, ServerLevel level, CompoundTag data, long ticks) {
        long[] jobs = data.getLongArray("grade").orElseThrow();
        int index = data.getIntOr("earthIndex", 0);
        var pos = BlockPos.of(jobs[index]);
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        boolean cutting = index < data.getIntOr("cutCount", 0);
        if (!level.isLoaded(pos) || !Plots.of(level).owns(worker.getUUID(), plot)) return;
        var state = level.getBlockState(pos);
        if (cutting ? state.isAir() : soil(state)) {
            next(data, index, jobs.length);
            return;
        }
        if (cutting ? !soil(state) : !state.isAir()) {
            data.putString("blocked", "terrain");
            return;
        }
        if (!Territory.around(plot).approach(worker, pos, 1)) return;
        long duration = cutting ? Math.round(Math.ceil(30 * state.getDestroySpeed(level, pos))) * 100 : 2000;
        long progress = ticks + data.getLongOr("earthTime", 0);
        data.putLong("earthTime", Math.min(progress, duration));
        if (progress < duration) return;
        var stock = new Stock(worker.getInventory());
        if (cutting ? !stock.add(Block.getDrops(state, level, pos, null)) : !stock.take(Blocks.DIRT, 1)) {
            data.putString("blocked", cutting ? "full" : "dirt");
            return;
        }
        var replacement = cutting ? Blocks.AIR : Blocks.DIRT;
        if (stock.commit(() -> level.getBlockState(pos) == state
            && level.setBlock(pos, replacement.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS))) {
            if (!data.getBooleanOr("replay", false)) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            next(data, index, jobs.length);
        }
    }

    private static void next(CompoundTag data, int index, int length) {
        data.remove("earthTime");
        data.remove("blocked");
        if (index + 1 < length) data.putInt("earthIndex", index + 1);
        else {
            data.remove("grade");
            data.remove("cutCount");
            data.remove("earthIndex");
            data.putString("task", "idle");
        }
    }
}
