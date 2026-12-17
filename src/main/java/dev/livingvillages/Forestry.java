package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.*;

final class Forestry implements Economy {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final Territory area;
    private final Wood wood;
    private final Plots plots;

    Forestry(Villager worker, ServerLevel level, CompoundTag data) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        area = Territory.around(BlockPos.of(data.getLongOr("plot", 0)));
        wood = new Wood(data.getStringOr("wood", "oak"));
        plots = Plots.of(level);
    }

    private boolean accessible(BlockPos p) {
        return area.contains(p) && level.hasChunkAt(p) && !plots.protectedAt(p);
    }

    private boolean claim(BlockPos p) {
        return plots.claim(worker.getUUID(), p, level.getGameTime());
    }

    private void scan() {
        int cursor = data.getIntOr("scan", 0);
        for (int i = 0; i < 12; i++) {
            int index = cursor++ % 2304;
            int x = area.x() + index % 48, z = area.z() + index / 48;
            if (!level.hasChunkAt(x, z)) continue;
            var top = Territory.surface(level, x, z).below();
            if (level.getBlockState(top).is(Blocks.SNOW)) top = top.below();
            if (!accessible(top) || !level.getBlockState(top).is(BlockTags.LOGS)) continue;
            var base = top;
            while (top.getY() - base.getY() < 48 && level.getBlockState(base.below()).is(BlockTags.LOGS)) base = base.below();
            var ground = level.getBlockState(base.below());
            if (top.getY() - base.getY() < 2 || (!ground.is(BlockTags.DIRT) && !ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT)
                && !ground.is(Blocks.MANGROVE_ROOTS) && !ground.is(Blocks.MUDDY_MANGROVE_ROOTS))) continue;
            if (!claim(base)) continue;
            boolean harvestLeaves = data.getBooleanOr("shears", false) && data.getIntOr("tier", 0) >= 3
                && data.getIntOr("leafDemand", 0) > worker.getInventory().countItem(wood.block("leaves").asItem());
            plots.survey(worker.getUUID(), new TreeSurvey(level, base, area, harvestLeaves));
            data.putInt("scan", cursor % 2304);
            return;
        }
        data.putInt("scan", cursor % 2304);
        if (cursor >= 2304 && !data.contains("tree")) {
            int need = wood.width() * wood.width();
            if (worker.getInventory().countItem(wood.seed().asItem()) < need) {
                Stock bag = new Stock(worker.getInventory());
                int missing = need - worker.getInventory().countItem(wood.seed().asItem());
                if (bag.add(List.of(new ItemStack(wood.seed(), missing)))) bag.commit(() -> true);
            }
            data.putBoolean("plant", true);
        }
    }

    private boolean claimRoots(long[] tree) {
        int count = Math.min(data.getIntOr("roots", 1), tree.length);
        for (int i = 0; i < count; i++) if (!claim(BlockPos.of(tree[i]))) return false;
        return true;
    }

    private void findTree() {
        UUID owner = worker.getUUID();
        var survey = plots.survey(owner);
        if (survey == null) {
            scan();
            return;
        }
        if (!survey.step(level)) return;
        plots.finishSurvey(owner);
        if (!survey.reserve(level, owner, data)) plots.release(owner);
    }

    private void clearTree(boolean plant) {
        plots.release(worker.getUUID());
        data.remove("tree");
        data.remove("selectedLeaf");
        data.remove("treeGoal");
        data.remove("treeRouteUntil");
        data.remove("passage");
        data.remove("passageTime");
        data.remove("approachTicks");
        data.remove("roots");
        data.remove("progress");
        data.putBoolean("plant", plant);
        data.putString("task", "idle");
    }

    /** Применяет рабочее время к текущему блоку дерева.
     * @param workTicks доступные рабочие тики с учётом эффективности в сотых долях тика
     * @return истина, если изменён блок или завершена посадка
     */
    @Override
    public boolean advance(long workTicks) {
        Activity.set(data, "planting");
        if (data.getBooleanOr("plant", false) && plant()) return true;
        Activity.set(data, "searching_trees");
        if (!data.contains("tree")) findTree();
        if (!data.contains("tree")) return false;
        long[] tree = data.getLongArray("tree").orElseThrow();
        int index = data.getIntOr("cut", 0);
        if (index >= tree.length) {
            clearTree(true);
            return false;
        }
        boolean leaves = index >= data.getIntOr("logs", tree.length);
        Activity.set(data, "walking");
        if (leaves) {
            if (!data.getBooleanOr("shears", false) || data.getIntOr("tier", 0) < 3
                || worker.getInventory().countItem(wood.block("leaves").asItem()) >= data.getIntOr("leafDemand", 0)) {
                clearTree(true);
                return false;
            }
            if (data.getIntOr("selectedLeaf", -1) != index) {
                int nearest = -1;
                double distance = Double.MAX_VALUE;
                for (int i = index; i < tree.length; i++) {
                    var leaf = BlockPos.of(tree[i]);
                    double d = leaf.distToCenterSqr(worker.position());
                    if (d >= distance || !level.isLoaded(leaf)) continue;
                    var state = level.getBlockState(leaf);
                    if (!state.is(wood.block("leaves")) || !TreeSurvey.naturalLeaf(state)) continue;
                    nearest = i;
                    distance = d;
                }
                if (nearest < 0) {
                    clearTree(true);
                    return false;
                }
                long swap = tree[index];
                tree[index] = tree[nearest];
                tree[nearest] = swap;
                data.putLongArray("tree", tree);
                data.putInt("selectedLeaf", index);
            }
        }
        var pos = BlockPos.of(tree[index]);
        if (!accessible(pos) || !claimRoots(tree) || !claim(pos)
            || data.getIntOr("approachTicks", 0) > 1200) {
            clearTree(false);
            return false;
        }
        var state = level.getBlockState(pos);
        boolean log = state.is(BlockTags.LOGS);
        boolean expectedLog = index < data.getIntOr("logs", tree.length);
        if (log != expectedLog || (log && data.contains("trunk")
            && !data.getStringOr("trunk", "").equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(state.getBlock()).toString())) || (!log && !TreeSurvey.naturalLeaf(state))) {
            data.putInt("cut", index + 1);
            return false;
        }
        boolean base = log && index < data.getIntOr("roots", 1);
        if (log && !data.getBooleanOr("replay", false)) {
            var approach = new TreeApproach(area, level, worker);
            if (base && approach.beside(pos)) {
                worker.getNavigation().stop();
            } else if (base || !area.inReach(worker, pos, 3)) {
                data.putInt("approachTicks", data.getIntOr("approachTicks", 0) + 1);
                var leaf = approach.obstacle(pos);
                if (leaf != null && claim(leaf)) {
                    worker.getNavigation().stop();
                    if (data.getLongOr("passage", Long.MIN_VALUE) != leaf.asLong()) {
                        data.putLong("passage", leaf.asLong());
                        data.remove("passageTime");
                    }
                    data.remove("treeRouteUntil");
                    return cut(leaf, level.getBlockState(leaf), workTicks, true);
                }
                approach.walk(base ? pos : pos.atY(worker.blockPosition().getY()), data);
                return false;
            }
        }
        if (!base && !area.approach(worker, pos, 1)) {
            data.putInt("approachTicks", data.getIntOr("approachTicks", 0) + 1);
            return false;
        }
        data.remove("approachTicks");
        return cut(pos, state, workTicks, false);
    }

    private boolean cut(BlockPos pos, net.minecraft.world.level.block.state.BlockState state, long workTicks, boolean passage) {
        boolean log = state.is(BlockTags.LOGS);
        String timer = passage ? "passageTime" : "progress";
        boolean shear = !log && data.getIntOr("tier", 0) >= 3 && data.getBooleanOr("shears", false)
            && state.is(wood.block("leaves"))
            && worker.getInventory().countItem(state.getBlock().asItem()) < data.getIntOr("leafDemand", 0);
        var tool = shear ? new ItemStack(net.minecraft.world.item.Items.SHEARS) : Equipment.axe(data);
        WorkAction.look(worker, data, pos);
        if (log || shear || passage) {
            Activity.set(data, passage ? "clearing_leaves" : shear ? "shearing" : "chopping");
            WorkDisplay.show(worker, tool);
            long progress = data.getLongOr(timer, 0) + workTicks;
            data.putLong(timer, progress);
            if (!data.getBooleanOr("replay", false) && worker.tickCount % 4 == 0) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            if (progress < Math.ceil(30 * state.getDestroySpeed(level, pos) / tool.getDestroySpeed(state)) * 100) return false;
        }
        Stock bag = new Stock(worker.getInventory());
        if (!bag.add(Block.getDrops(state, level, pos, null, worker, tool))) {
            data.putBoolean("full", true);
            return false;
        }
        if (!bag.commit(() -> level.getBlockState(pos) == state && level.setBlock(pos, Blocks.AIR.defaultBlockState(),
            Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS))) return false;
        if (log) LeafHarvest.of(level).felled(level, pos, worker.getUUID());
        WorkAction.broken(worker, data, pos, state);
        if (passage) {
            data.remove("passage");
            data.remove("approachTicks");
        } else data.putInt("cut", data.getIntOr("cut", 0) + 1);
        data.remove(timer);
        return true;
    }

    private long[] plantOrder() {
        return plantOrder(PlotLayout.of(data), area, wood);
    }

    static long[] plantOrder(PlotLayout layout, Territory area, Wood wood) {
        var center = layout.at(4, 0, 4);
        List<BlockPos> columns = new ArrayList<>();
        for (int x = area.x() + 5; x + wood.width() <= area.x() + 43; x += 5) {
            for (int z = area.z() + 5; z + wood.width() <= area.z() + 43; z += 5) {
                columns.add(new BlockPos(x, center.getY(), z));
            }
        }
        columns.sort(Comparator.comparingDouble(center::distSqr));
        return columns.stream().mapToLong(BlockPos::asLong).toArray();
    }

    private boolean plant() {
        int width = wood.width();
        if (worker.getInventory().countItem(wood.seed().asItem()) < width * width) {
            data.remove("plant");
            return false;
        }
        long[] order = data.getLongArray("plantOrder").orElseGet(this::plantOrder);
        if (!data.contains("plantOrder")) data.putLongArray("plantOrder", order);
        int index = data.getIntOr("plantIndex", 0);
        var pos = data.contains("plantPos") ? BlockPos.of(data.getLongOr("plantPos", 0)) : null;
        if (pos == null) {
            if (index >= order.length) {
                data.putInt("plantIndex", 0);
                data.remove("plant");
                return false;
            }
            var column = BlockPos.of(order[index]);
            data.putInt("plantIndex", index + 1);
            if (!level.hasChunkAt(column)) return true;
            pos = Territory.surface(level, column.getX(), column.getZ());
            if (level.getBlockState(pos.below()).is(Blocks.SNOW)) pos = pos.below();
        }
        var seed = wood.seed().defaultBlockState();
        List<BlockPos> cells = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                var p = pos.offset(x, 0, z);
                if (!area.contains(p.offset(-5, 0, -5)) || !area.contains(p.offset(5, 0, 5))
                    || !plots.plantingSpace(p)
                    || ((!data.contains("plantPos") || worker.tickCount % 20 == 0) && FireResponse.nearLava(level, p))
                    || !Territory.replaceable(level, p) || !seed.canSurvive(level, p) || !claim(p)) {
                    data.remove("plantPos");
                    plots.release(worker.getUUID());
                    return true;
                }
                cells.add(p);
            }
        }
        if (!data.contains("plantPos")) data.putLong("plantStart", level.getGameTime());
        if (level.getGameTime() - data.getLongOr("plantStart", level.getGameTime()) > 900) {
            data.remove("plantPos");
            plots.release(worker.getUUID());
            return true;
        }
        data.putLong("plantPos", pos.asLong());
        if (!area.approach(worker, pos, 1)) return true;
        Stock bag = new Stock(worker.getInventory());
        if (bag.take(wood.seed(), cells.size()) && bag.commit(() -> {
            List<BlockPos> changed = new ArrayList<>();
            for (var p : cells) {
                if (!level.setBlockAndUpdate(p, seed)) {
                    changed.forEach(q -> level.setBlockAndUpdate(q, Blocks.AIR.defaultBlockState()));
                    return false;
                }
                changed.add(p);
            }
            return true;
        })) {
            Seedlings.plant(data, pos);
            data.putInt("plantIndex", 0);
            data.remove("plant");
            data.remove("plantPos");
            plots.release(worker.getUUID());
        }
        return true;
    }
}
