package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/** Подготавливает ровное основание из грунта, добытого на том же участке. */
final class Groundwork {
    private static final int MAX_EDITS = 96;
    private final List<BlockPos> trees = new ArrayList<>();
    private final List<BlockPos> cuts = new ArrayList<>();
    private BlockPos plantingSpot;
    private final List<BlockPos> fills = new ArrayList<>();

    static boolean soil(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK);
    }

    static Groundwork inspect(ServerLevel level, BlockPos plot, BlockPos bench, int available) {
        return inspect(level, new PlotLayout(plot, 0), bench, available);
    }

    static Groundwork inspect(ServerLevel level, PlotLayout layout, BlockPos bench, int available) {
        var plan = survey(level, layout, bench);
        return plan != null && plan.shortage(available) == 0 ? plan : null;
    }

    static boolean sand(BlockState state) {
        return state.is(Blocks.SAND) || state.is(Blocks.RED_SAND);
    }

    static Groundwork survey(ServerLevel level, PlotLayout layout, BlockPos bench) {
        var plan = new Groundwork();
        for (int x = 0; x < PlotLayout.SIZE; x++) {
            for (int z = -1; z < PlotLayout.SIZE + PlotLayout.CELL; z++) {
                var p = layout.at(x, 0, z);
                var top = level.getBlockState(p);
                var below = level.getBlockState(p.below());
                var above = level.getBlockState(p.above());
                if (below.is(net.minecraft.tags.BlockTags.LOGS) || top.is(net.minecraft.tags.BlockTags.LOGS)
                    || above.is(net.minecraft.tags.BlockTags.LOGS)) {
                    var root = below.is(net.minecraft.tags.BlockTags.LOGS) ? p.below()
                        : top.is(net.minecraft.tags.BlockTags.LOGS) ? p : p.above();
                    if (!TreeSurvey.standingTree(level, root)) return null;
                    plan.trees.add(root);
                    if (root.equals(p.above())) {
                        if (!soil(top) || !below.isSolidRender()) return null;
                        plan.cuts.add(p);
                    } else if (root.equals(p.below())) plan.fills.add(p.below());
                    if (plan.cost() > MAX_EDITS) return null;
                    continue;
                }
                if (!SiteClearance.vegetation(above)) return null;
                if (p.equals(bench) && below.isSolidRender()) {
                    if (p.equals(layout.bench()) && sand(below)) return null;
                    continue;
                }
                if (!SiteClearance.vegetation(top)) {
                    if (!soil(top) || !below.isSolidRender() || p.equals(layout.bench())) return null;
                    plan.cuts.add(p);
                }
                if (below.is(Blocks.WATER) || below.isAir() && level.getBlockState(p.below(2)).isSolidRender()) {
                    plan.fills.add(p.below());
                } else if (!below.isSolidRender() || !below.getFluidState().isEmpty()) return null;
                else if (p.equals(layout.bench()) && sand(below)) plan.fills.add(p.below());
                if (plan.cost() > MAX_EDITS) return null;
            }
        }
        if (FireResponse.nearLava(level, layout.bench())) return null;
        plan.orderFromShore(level, bench);
        return plan;
    }

    private void orderFromShore(ServerLevel level, BlockPos bench) {
        if (fills.size() < 2) return;
        fills.sort(java.util.Comparator.comparingInt(p -> p.distManhattan(bench)));
        var pending = new java.util.LinkedHashSet<>(fills);
        fills.clear();
        while (!pending.isEmpty()) {
            var edge = new ArrayList<BlockPos>();
            for (var p : pending) {
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var neighbor = p.relative(side);
                    if (pending.contains(neighbor) || !level.isLoaded(neighbor)) continue;
                    if (fills.contains(neighbor) || Access.stand(level, neighbor.above())) {
                        edge.add(p);
                        break;
                    }
                }
            }
            if (edge.isEmpty()) {
                fills.addAll(pending);
                break;
            }
            pending.removeAll(edge);
            fills.addAll(edge);
        }
    }

    int shortage(int available) {
        return Math.max(0, fills.size() - cuts.size() - available);
    }

    void protectSeed(BlockPos seed) {
        if (plantingSpot == null) plantingSpot = seed;
    }

    void prepareSeed(ServerLevel level, BlockPos seed, int width) {
        protectSeed(seed);
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                var ground = seed.offset(x, -1, z);
                var state = level.getBlockState(ground);
                if (sand(state) || state.is(Blocks.WATER)) fills.add(ground);
            }
        }
    }

    int effort() {
        return cost() + trees.size() * 6;
    }

    boolean queueTrees(CompoundTag data, PlotLayout lot, Wood wood) {
        if (trees.isEmpty()) return false;
        var clearing = new CompoundTag();
        clearing.putLong("plot", lot.origin().asLong());
        clearing.putInt("rotation", lot.turn());
        clearing.putString("wood", wood.type());
        clearing.putLongArray("roots", trees.stream().mapToLong(BlockPos::asLong).toArray());
        data.put("clearing", clearing);
        return true;
    }

    int cost() {
        return cuts.size() + fills.size();
    }

    void save(CompoundTag data) {
        if (cost() == 0) return;
        if (plantingSpot != null) data.putLong("gradeSeed", plantingSpot.asLong());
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
        if (cutting ? !soil(state) : !(state.isAir() || state.is(Blocks.WATER) || sand(state))) {
            data.putString("blocked", "terrain");
            return;
        }
        var area = Territory.around(plot);
        if (!cutting && !PlotLayout.of(data).contains(pos) && !Plots.of(level).plantingSpace(pos)) {
            next(data, index, jobs.length);
            return;
        }
        if (!cutting && DirtGathering.needed(worker, level, data, jobs.length - index)) {
            DirtGathering.advance(worker, level, data, area, ticks);
            return;
        }
        var standBy = cutting ? pos : pos.above();
        if (!data.getBooleanOr("replay", false) && !DryRoute.approach(worker, level, area, standBy)) {
            if (!cutting && worker.tickCount % 40 == 0 && worker.getNavigation().isDone()
                && DryRoute.to(worker, level, area, standBy) == null) {
                // Подсыпаем от доступного берега, затем возвращаемся к дальним клеткам.
                System.arraycopy(jobs, index + 1, jobs, index, jobs.length - index - 1);
                jobs[jobs.length - 1] = pos.asLong();
                data.putLongArray("grade", jobs);
                data.remove("earthTime");
                data.putString("blocked", "no dry approach");
            }
            return;
        }
        int flags = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;
        if (cutting) {
            var removal = new BlockRemoval(worker, data, pos, state);
            if (!removal.ready("earthTime", ticks, removal.duration(net.minecraft.world.item.ItemStack.EMPTY))) return;
            var result = removal.excavate(worker.getInventory(), flags);
            if (result == BlockRemoval.Result.FULL) data.putString("blocked", "full");
            if (result == BlockRemoval.Result.REMOVED) next(data, index, jobs.length);
            return;
        }
        var stock = new Stock(worker.getInventory());
        if (!stock.take(Blocks.DIRT, 1)) {
            data.putString("blocked", "dirt");
            return;
        }
        if (sand(state) && !stock.add(Block.getDrops(state, level, pos, null))) {
            data.putString("blocked", "full");
            return;
        }
        if (stock.commit(() -> level.getBlockState(pos) == state
            && BlockPlacement.place(worker, data, pos, Blocks.DIRT.defaultBlockState(), flags, ticks))) {
            next(data, index, jobs.length);
        }
    }

    private static void next(CompoundTag data, int index, int length) {
        data.remove("earthTime");
        data.remove("blocked");
        if (index + 1 < length) data.putInt("earthIndex", index + 1);
        else {
            data.remove("grade");
            data.remove("gradeSeed");
            DirtGathering.finish(data);
            data.remove("cutCount");
            data.remove("earthIndex");
            data.putString("task", "idle");
        }
    }
}
