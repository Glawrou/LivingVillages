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
import net.minecraft.world.level.block.LeavesBlock;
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
            if (!accessible(top) || !level.getBlockState(top).is(BlockTags.LOGS)) continue;
            var base = top;
            while (top.getY() - base.getY() < 48 && level.getBlockState(base.below()).is(BlockTags.LOGS)) base = base.below();
            if (top.getY() - base.getY() < 2 || !level.getBlockState(base.below()).is(BlockTags.DIRT)) continue;
            if (!claim(base)) continue;
            List<Long> logs = new ArrayList<>(), leaves = new ArrayList<>();
            for (var p = base; p.getY() <= top.getY(); p = p.above()) logs.add(p.asLong());
            for (var p : BlockPos.betweenClosed(top.offset(-3, -4, -3), top.offset(3, 2, 3))) {
                if (accessible(p) && naturalLeaf(p) && claim(p.immutable())) leaves.add(p.asLong());
            }
            if (leaves.isEmpty()) {
                plots.release(worker.getUUID());
                continue;
            }
            data.putInt("logs", logs.size());
            data.putString("trunk", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(base).getBlock()).toString());
            logs.addAll(leaves);
            data.putLongArray("tree", logs.stream().mapToLong(Long::longValue).toArray());
            data.putInt("cut", 0);
            data.putLong("started", level.getGameTime());
            data.putString("task", "cut");
            break;
        }
        data.putInt("scan", cursor % 2304);
        if (cursor >= 2304 && !data.contains("tree")) {
            int need = wood.width() * wood.width();
            if (!data.getBooleanOr("starter", false) && worker.getInventory().countItem(wood.seed().asItem()) == 0) {
                Stock bag = new Stock(worker.getInventory());
                if (bag.add(List.of(new ItemStack(wood.seed(), need))) && bag.commit(() -> true)) data.putBoolean("starter", true);
            }
            data.putBoolean("plant", true);
        }
    }

    private boolean naturalLeaf(BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(BlockTags.LEAVES) && !state.getValueOrElse(LeavesBlock.PERSISTENT, true);
    }

    private void clearTree(boolean plant) {
        plots.release(worker.getUUID());
        data.remove("tree");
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
        if (data.getBooleanOr("plant", false) && plant()) return true;
        if (!data.contains("tree")) scan();
        if (!data.contains("tree")) return false;
        long[] tree = data.getLongArray("tree").orElseThrow();
        int index = data.getIntOr("cut", 0);
        if (index >= tree.length) {
            clearTree(true);
            return false;
        }
        var pos = BlockPos.of(tree[index]);
        if (!accessible(pos) || !claim(BlockPos.of(tree[0])) || !claim(pos)
            || level.getGameTime() - data.getLongOr("started", 0) > 2400) {
            clearTree(false);
            return false;
        }
        var state = level.getBlockState(pos);
        boolean log = state.is(BlockTags.LOGS);
        boolean expectedLog = index < data.getIntOr("logs", tree.length);
        if (log != expectedLog || (log && data.contains("trunk")
            && !data.getStringOr("trunk", "").equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(state.getBlock()).toString())) || (!log && !naturalLeaf(pos))) {
            data.putInt("cut", index + 1);
            return false;
        }
        if (!area.approach(worker, pos, 1)) return false;
        boolean shear = !log && data.getIntOr("tier", 0) == 3 && data.getBooleanOr("shears", false)
            && worker.getInventory().countItem(state.getBlock().asItem()) < 16;
        var tool = shear ? new ItemStack(net.minecraft.world.item.Items.SHEARS) : Equipment.axe(data);
        if (log) {
            long progress = data.getLongOr("progress", 0) + workTicks;
            data.putLong("progress", progress);
            if (!data.getBooleanOr("replay", false) && worker.tickCount % 8 == 0) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            if (progress < Math.ceil(30 * state.getDestroySpeed(level, pos) / tool.getDestroySpeed(state)) * 100) return false;
        }
        Stock bag = new Stock(worker.getInventory());
        if (!bag.add(Block.getDrops(state, level, pos, null, worker, tool))) {
            data.putBoolean("full", true);
            return false;
        }
        if (!bag.commit(() -> level.getBlockState(pos) == state && level.setBlock(pos, Blocks.AIR.defaultBlockState(),
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS))) return false;
        data.putInt("cut", index + 1);
        data.remove("progress");
        return true;
    }

    private boolean plant() {
        int width = wood.width();
        if (worker.getInventory().countItem(wood.seed().asItem()) < width * width) {
            data.remove("plant");
            return false;
        }
        int index = data.getIntOr("plantIndex", 0);
        var pos = data.contains("plantPos") ? BlockPos.of(data.getLongOr("plantPos", 0)) : null;
        if (pos == null) {
            int x = area.x() + index % 10 * 5, z = area.z() + index / 10 * 5;
            data.putInt("plantIndex", (index + 1) % 100);
            if (!level.hasChunkAt(x, z)) return true;
            pos = Territory.surface(level, x, z);
        }
        var seed = wood.seed().defaultBlockState();
        List<BlockPos> cells = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                var p = pos.offset(x, 0, z);
                if (!accessible(p) || !level.getBlockState(p).isAir() || !seed.canSurvive(level, p) || !claim(p)) {
                    data.remove("plantPos");
                    if (index == 99) data.remove("plant");
                    return true;
                }
                cells.add(p);
            }
        }
        if (!data.contains("plantPos")) data.putLong("plantStart", level.getGameTime());
        if (level.getGameTime() - data.getLongOr("plantStart", level.getGameTime()) > 300) {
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
            data.putLong("sapling", pos.asLong());
            data.remove("plant");
            data.remove("plantPos");
            plots.release(worker.getUUID());
        }
        return true;
    }
}
