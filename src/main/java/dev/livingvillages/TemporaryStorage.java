package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import java.util.List;

/** Управляет временными сундуками по краям участка на время перестройки. */
final class TemporaryStorage {
    private static final int LIMIT = 20;
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos plot;

    TemporaryStorage(Villager worker, ServerLevel level, CompoundTag data) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        plot = BlockPos.of(data.getLongOr("plot", 0));
    }

    static BlockPos position(CompoundTag data, int index) {
        return PlotLayout.of(data).at(index % 5 * 2, index / 10 * 2, 9 + index / 5 % 2 * 2);
    }

    static int count(CompoundTag data) {
        return Math.clamp(data.getIntOr("boxes", data.contains("moving") ? 2 : 0), 0, LIMIT);
    }

    static int required(Container chest, Blueprint previous) {
        int slots = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) if (!chest.getItem(i).isEmpty()) slots++;
        for (var entry : previous.bill().entrySet()) {
            int max = new ItemStack(entry.getKey()).getMaxStackSize();
            slots += Math.ceilDiv(entry.getValue(), max);
        }
        return Math.max(2 * Math.ceilDiv(chest.getContainerSize(), 27), Math.ceilDiv(slots, 27));
    }

    private ChestBlockEntity box(int index) {
        var pos = position(data, index);
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ChestBlockEntity box
            && box.getPersistentData().getStringOr("livingvillages", "").equals(worker.getStringUUID())) return box;
        return null;
    }

    Container contents() {
        Container result = null;
        for (int i = 0; i < count(data); i++) {
            var current = box(i);
            if (current == null) return null;
            result = result == null ? current : new CompoundContainer(result, current);
        }
        return result;
    }

    boolean create(int amount, Stock stock) {
        int first = count(data);
        if (first + amount > LIMIT || !Plots.of(level).owns(worker.getUUID(), plot)) return false;
        for (int i = first; i < first + amount; i++) {
            var pos = position(data, i);
            if (!level.isLoaded(pos) || !Territory.replaceable(level, pos)) return false;
        }
        return stock.commit(() -> {
            for (int i = first; i < first + amount; i++) {
                var pos = position(data, i);
                if (!level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState())) {
                    for (int k = first; k < i; k++) {
                        if (box(k) != null && box(k).isEmpty()) level.setBlockAndUpdate(position(data, k), Blocks.AIR.defaultBlockState());
                    }
                    return false;
                }
                var box = (ChestBlockEntity)level.getBlockEntity(pos);
                box.getPersistentData().putString("livingvillages", worker.getStringUUID());
                box.setChanged();
            }
            data.putInt("boxes", first + amount);
            return true;
        });
    }

    void expand(Container all, Wood wood, Blueprint next, long ticks) {
        var planks = wood.block("planks");
        int spare = all.countItem(planks.asItem()) - Upgrade.to(next).needed().getOrDefault(planks.asItem(), 0);
        var stock = new Stock(all);
        int needed = next.chests().size() - Blueprint.current(data).chests().size();
        if (all.countItem(Blocks.CHEST.asItem()) <= needed || !stock.take(Blocks.CHEST, 1)) {
            if (spare < 8 || !stock.take(planks, 8)) {
                data.putString("blocked", "storage_materials");
                return;
            }
        }
        if (!Access.reach(worker, data, BlockPos.of(data.getLongOr("bench", PlotLayout.of(data).bench().asLong())))) return;
        long time = Math.min(2000L, data.getLongOr("expand", 0) + ticks);
        data.putLong("expand", time);
        if (time < 2000) return;
        if (create(1, stock)) {
            data.remove("blocked");
            data.remove("expand");
        } else data.putString("blocked", "storage_space");
    }

    void recover(Container chest, Container temporary) {
        if (!Rebuild.transfer(temporary, chest)) {
            data.putString("blocked", "return_full");
            return;
        }
        int index = count(data) - 1;
        var current = box(index);
        if (current == null || !current.isEmpty()) return;
        var stock = new Stock(chest);
        if (!stock.add(List.of(new ItemStack(Blocks.CHEST)))) {
            data.putString("blocked", "return_full");
            return;
        }
        if (!stock.commit(() -> current.isEmpty() && level.setBlockAndUpdate(position(data, index),
            Blocks.AIR.defaultBlockState()))) return;
        data.putInt("boxes", index);
        if (index == 0) {
            data.remove("boxes");
            data.remove("moving");
            data.remove("blocked");
        }
    }
}
