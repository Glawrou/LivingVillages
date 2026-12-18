package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Переносит содержимое одного сундука за рейс. Между точками вещи принадлежат сохранённому грузу. */
final class ChestHaul {
    enum Result { DONE, BUSY, FULL }

    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final PersonalStorage storage;

    ChestHaul(Villager worker, ServerLevel level, CompoundTag data) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        storage = new PersonalStorage(level, worker);
    }

    Result advance(boolean returning) {
        var house = HouseSites.stores(data);
        var yard = new ArrayList<BlockPos>();
        for (int i = 0; i < TemporaryStorage.count(data); i++) yard.add(TemporaryStorage.position(data, i));
        if (data.contains("haul")) return deliver(returning ? house : yard);
        var sources = returning ? yard : house;
        for (var pos : sources) {
            var box = storage.at(pos);
            if (box == null) return Result.BUSY;
            if (box.isEmpty()) continue;
            Activity.set(data, "collecting");
            if (!Access.chest(worker, data, pos, 1)) return Result.BUSY;
            var stacks = boxContents(box);
            if (stacks.isEmpty()) return Result.BUSY;
            if (save(stacks)) {
                box.clearContent();
                box.setChanged();
            }
            return Result.BUSY;
        }
        return Result.DONE;
    }

    private static List<ItemStack> boxContents(net.minecraft.world.Container box) {
        var stacks = new ArrayList<ItemStack>();
        for (int i = 0; i < box.getContainerSize(); i++) {
            var item = box.getItem(i);
            if (!item.isEmpty()) stacks.add(item);
        }
        return stacks;
    }

    private boolean save(List<ItemStack> stacks) {
        if (stacks.isEmpty()) {
            data.remove("haul");
            return true;
        }
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var tag = ItemStack.CODEC.listOf().encodeStart(ops, stacks).result();
        if (tag.isEmpty()) {
            data.putString("blocked", "cannot save cargo");
            return false;
        }
        data.put("haul", tag.get());
        return true;
    }

    private Result deliver(List<BlockPos> targets) {
        Activity.set(data, "carrying_chest");
        WorkDisplay.show(worker, new ItemStack(net.minecraft.world.level.block.Blocks.CHEST));
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var decoded = ItemStack.CODEC.listOf().parse(ops, data.get("haul")).result();
        if (decoded.isEmpty()) {
            data.putString("blocked", "cannot read cargo");
            return Result.BUSY;
        }
        for (var pos : targets) {
            var box = storage.at(pos);
            if (box == null) continue;
            var stock = new Stock(box);
            var left = new ArrayList<ItemStack>();
            boolean moved = false;
            for (var stack : decoded.get()) {
                int count = stock.insert(stack);
                if (count > 0) moved = true;
                if (count < stack.getCount()) left.add(stack.copyWithCount(stack.getCount() - count));
            }
            if (!moved) continue;
            if (!Access.chest(worker, data, pos, 1)) return Result.BUSY;
            if (save(left)) stock.commit();
            return Result.BUSY;
        }
        return Result.FULL;
    }
}
