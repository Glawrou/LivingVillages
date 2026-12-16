package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import java.util.List;

final class Rebuild {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos origin;
    private final Wood wood;
    private final Container chest;

    Rebuild(Villager worker, ServerLevel level, CompoundTag data, Container chest) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        this.chest = chest;
        origin = BlockPos.of(data.getLongOr("plot", 0));
        wood = new Wood(data.getStringOr("wood", "oak"));
    }

    private BlockPos spot(int index) {
        return origin.offset(7 + 2 * index, 0, 10);
    }

    private ChestBlockEntity temporary(int index) {
        var pos = spot(index);
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ChestBlockEntity box
            && box.getPersistentData().getStringOr("livingvillages", "").equals(worker.getStringUUID())) return box;
        return null;
    }

    private Blueprint plan(int tier) {
        return Blueprint.get(tier, wood, data.getIntOr("rotation", 0));
    }

    private boolean begin(int next) {
        if (next == 0 || !level.isLoaded(spot(0)) || !level.isLoaded(spot(1))) return false;
        var stock = new Stock(chest);
        if (!stock.take(wood.block("planks"), 16)) return false;
        for (var e : plan(next).bill().entrySet()) {
            if (chest.countItem(e.getKey()) < e.getValue() + (e.getKey() == wood.block("planks").asItem() ? 16 : 0)) return false;
        }
        for (int i = 0; i < 2; i++) if (!level.getBlockState(spot(i)).isAir()) return false;
        if (!stock.commit(() -> {
            for (int i = 0; i < 2; i++) {
                var pos = spot(i);
                if (!level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState())) {
                    if (i == 1) level.setBlockAndUpdate(spot(0), Blocks.AIR.defaultBlockState());
                    return false;
                }
                var box = (ChestBlockEntity)level.getBlockEntity(pos);
                box.getPersistentData().putString("livingvillages", worker.getStringUUID());
                box.setChanged();
            }
            return true;
        })) return false;
        data.putInt("target", next);
        data.putInt("remove", plan(next - 1).parts().size() - 1);
        data.putBoolean("moving", true);
        return true;
    }

    static boolean transfer(Container from, Container to) {
        for (int i = 0; i < from.getContainerSize(); i++) {
            var stack = from.getItem(i);
            if (stack.isEmpty()) continue;
            Stock stock = new Stock(to);
            if (!stock.add(List.of(stack))) return false;
            if (stock.commit(() -> true)) from.setItem(i, ItemStack.EMPTY);
        }
        return true;
    }

    boolean advance(long ticks) {
        if (!data.contains("moving")) return begin(Equipment.nextTier(data));
        var a = temporary(0);
        var b = temporary(1);
        if (a == null || b == null) return true;
        Container storage = new CompoundContainer(a, b);
        if (data.contains("remove")) {
            if (!transfer(chest, storage)) return true;
            dismantle(storage, ticks);
        } else if (data.contains("target")) {
            new Construction(worker, level, data, storage).advance(ticks);
        } else if (transfer(storage, chest)) {
            var stock = new Stock(chest);
            if (stock.add(List.of(new ItemStack(Blocks.CHEST, 2))) && stock.commit(() -> {
                if (!storage.isEmpty()) return false;
                if (!level.setBlockAndUpdate(spot(0), Blocks.AIR.defaultBlockState())) return false;
                if (level.setBlockAndUpdate(spot(1), Blocks.AIR.defaultBlockState())) return true;
                level.setBlockAndUpdate(spot(0), Blocks.CHEST.defaultBlockState());
                return false;
            })) data.remove("moving");
        }
        return true;
    }

    private void dismantle(Container storage, long ticks) {
        int index = data.getIntOr("remove", -1);
        if (index < 0) {
            data.remove("remove");
            data.putInt("building", 0);
            return;
        }
        var part = plan(data.getIntOr("tier", 1)).parts().get(index);
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return;
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            data.putInt("remove", index - 1);
            return;
        }
        if (!state.is(part.state().getBlock()) || !Territory.around(origin).approach(worker, pos, 1)) return;
        long elapsed = ticks + data.getLongOr("break", 0);
        data.putLong("break", elapsed);
        if (elapsed < state.getDestroySpeed(level, pos) * 3000) return;
        var stock = new Stock(storage);
        if (!part.upper() && !stock.add(List.of(new ItemStack(state.getBlock())))) return;
        if (stock.commit(() -> level.setBlock(pos, Blocks.AIR.defaultBlockState(),
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS))) {
            data.remove("break");
            data.putInt("remove", index - 1);
        }
    }
}
