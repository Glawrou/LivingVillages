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

import java.util.List;

final class Rebuild {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos origin;
    private final Wood wood;
    private final Container chest;
    private final TemporaryStorage temporary;

    Rebuild(Villager worker, ServerLevel level, CompoundTag data, Container chest) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        this.chest = chest;
        temporary = new TemporaryStorage(worker, level, data);
        origin = BlockPos.of(data.getLongOr("plot", 0));
        wood = new Wood(data.getStringOr("wood", "oak"));
    }

    private Blueprint plan(int tier) {
        return Blueprint.get(tier, wood, data.getIntOr("rotation", 0));
    }

    private boolean begin(int next) {
        if (next <= 1 || new HouseSites(level, worker, data).busy()) return false;
        int count = TemporaryStorage.required(chest, plan(next - 1));
        int extra = plan(next).chests().size() - plan(next - 1).chests().size();
        if (chest.countItem(Blocks.CHEST.asItem()) < extra) return false;
        var stock = new Stock(chest);
        if (!stock.take(wood.block("planks"), 8 * count)) return false;
        for (var e : Upgrade.to(plan(next)).needed().entrySet()) {
            int reserve = e.getKey() == wood.block("planks").asItem() ? 8 * count : 0;
            if (chest.countItem(e.getKey()) < e.getValue() + reserve) return false;
        }
        if (!Construction.available(level, origin, data, plan(next), plan(next - 1))) return false;
        if (!temporary.create(count, stock)) return false;
        data.putBoolean("differential", true);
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
        if (data.contains("temporaryLeft")) {
            temporary.placeNext(ticks);
            return true;
        }
        Activity.set(data, data.contains("remove") ? "dismantling" : "moving");
        Container storage = temporary.contents();
        if (storage == null) {
            data.putString("blocked", "missing_storage");
            return true;
        }
        if (data.contains("remove")) {
            if (!data.contains("packed") && chest == null) return true;
            if (!data.contains("packed") && !transfer(chest, storage)) {
                temporary.expand(new CompoundContainer(chest, storage), wood, plan(data.getIntOr("target", 2)), ticks);
                return true;
            }
            if (new HouseSites(level, worker, data).pack()) dismantle(storage, ticks);
        } else if (data.contains("target")) {
            new Construction(worker, level, data, storage).advance(ticks);
        } else {
            if (chest != null) temporary.recover(chest, storage);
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
        if (data.getBooleanOr("differential", false) && (part.state().isAir()
                || !Upgrade.to(plan(data.getIntOr("target", 2))).remove().contains(part.offset()))) {
            data.putInt("remove", index - 1);
            return;
        }
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return;
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            data.putInt("remove", index - 1);
            return;
        }
        if (!state.is(part.state().getBlock())) {
            data.putString("blocked", "unexpected block " + part.offset());
            return;
        }
        if (!Territory.around(origin).buildFromOutside(worker, origin, pos)) {
            data.putString("blocked", "approaching " + part.offset());
            return;
        }
        data.remove("blocked");
        WorkAction.look(worker, data, pos);
        long elapsed = ticks + data.getLongOr("break", 0);
        data.putLong("break", elapsed);
        if (elapsed < 2000) return;
        var stock = new Stock(storage);
        if (!stock.add(part.materials())) {
            temporary.expand(storage, wood, plan(data.getIntOr("target", 2)), ticks);
            return;
        }
        if (stock.commit(() -> level.setBlock(pos, Blocks.AIR.defaultBlockState(),
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS))) {
            WorkAction.broken(worker, data, pos, state);
            data.remove("break");
            data.putInt("remove", index - 1);
        }
    }
}
