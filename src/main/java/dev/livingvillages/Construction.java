package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import java.util.Map;

final class Construction {
    private final BlockPos origin;
    private final CompoundTag data;
    private final ServerLevel level;
    private final Villager worker;
    private final Blueprint plan;
    private final Container supplies;

    Construction(Villager worker, ServerLevel level, CompoundTag data, Container supplies) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        this.supplies = supplies;
        origin = BlockPos.of(data.getLongOr("plot", 0));
        int tier = Math.max(1, data.getIntOr("tier", 0));
        plan = Blueprint.get(data.getIntOr("target", tier), new Wood(data.getStringOr("wood", "oak")),
            data.getIntOr("rotation", 0));
    }

    Map<net.minecraft.world.item.Item, Integer> bill() {
        return plan.bill();
    }

    private boolean ready() {
        if (plan.bill().entrySet().stream().anyMatch(e -> supplies.countItem(e.getKey()) < e.getValue())) return false;
        for (var part : plan.parts()) {
            var pos = origin.offset(part.offset());
            if (!level.isLoaded(pos) || !level.getBlockState(pos).canBeReplaced()
                || !level.getFluidState(pos).isEmpty()) return false;
        }
        return true;
    }

    boolean advance(long ticks) {
        int tier = data.getIntOr("tier", 0);
        if (!data.contains("building") && tier == 0) {
            if (!ready()) return false;
            data.putInt("building", 0);
        }
        int index = data.getIntOr("building", data.getIntOr("inspect", 0));
        if (index >= plan.parts().size()) {
            data.putInt("tier", data.getIntOr("target", Math.max(tier, 1)));
            data.remove("target");
            data.remove("building");
            data.remove("inspect");
            data.putString("task", "idle");
            return false;
        }
        var part = plan.parts().get(index);
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return data.contains("building");
        boolean building = data.contains("building");
        var current = level.getBlockState(pos);
        if (current.is(part.state().getBlock())) {
            data.putInt(building ? "building" : "inspect", index + 1);
            return building;
        }
        if (!current.canBeReplaced() || !level.getFluidState(pos).isEmpty()) {
            data.putString("blocked", "occupied");
            return false;
        }
        if (part.upper() && !level.getBlockState(pos.below()).is(part.state().getBlock())) {
            data.putInt(building ? "building" : "inspect", index - 1);
            return true;
        }
        var stock = new Stock(supplies);
        if (!part.upper() && !stock.take(part.state().getBlock(), 1)) {
            data.putString("blocked", "materials");
            return false;
        }
        if (!Territory.around(origin).approach(worker, pos, 1)) return true;
        data.putString("task", building ? "build" : "repair");
        WorkDisplay.show(worker, new net.minecraft.world.item.ItemStack(part.state().getBlock()));
        long time = data.getLongOr("place", 0) + ticks;
        data.putLong("place", time);
        if (time < 2000) return true;
        int flags = part.state().getBlock() instanceof DoorBlock ? Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE : Block.UPDATE_ALL;
        if (stock.commit(() -> level.getBlockState(pos) == current && level.setBlock(pos, part.state(), flags))) {
            if (!data.getBooleanOr("replay", false)) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            data.remove("place");
            data.remove("blocked");
            data.putInt(building ? "building" : "inspect", index + 1);
        }
        return true;
    }
}
