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

    private static boolean earth(Blueprint.Part part, net.minecraft.world.level.block.state.BlockState state) {
        return part.offset().getY() < 0 && (state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
            || state.is(net.minecraft.world.level.block.Blocks.DIRT) || state.is(net.minecraft.tags.BlockTags.DIRT)
            || state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || state.is(net.minecraft.world.level.block.Blocks.GRAVEL));
    }

    private boolean ready() {
        if (Equipment.nextTier(data) != 1) return false;
        for (var item : plan.bill().entrySet()) {
            if (supplies.countItem(item.getKey()) < item.getValue()) {
                data.putString("blocked", "missing " + item.getKey());
                return false;
            }
        }
        return available(level, origin, data, plan, null);
    }

    static boolean available(ServerLevel level, BlockPos origin, CompoundTag data, Blueprint next, Blueprint previous) {
        var occupied = new java.util.HashSet<BlockPos>();
        if (previous != null) {
            for (var part : previous.footprint()) {
                if (part.state().isAir()) continue;
                var pos = origin.offset(part.offset());
                if (!level.isLoaded(pos) || !level.getBlockState(pos).is(part.state().getBlock())) {
                    data.putString("blocked", "repair " + part.offset());
                    return false;
                }
                occupied.add(pos);
            }
        }
        for (var part : next.footprint()) {
            var pos = origin.offset(part.offset());
            if (occupied.contains(pos)) continue;
            if (!level.isLoaded(pos) || !level.getFluidState(pos).isEmpty()
                || !(SiteClearance.vegetation(level.getBlockState(pos)) || earth(part, level.getBlockState(pos)))) {
                data.putString("blocked", "occupied " + part.offset());
                return false;
            }
        }
        data.remove("blocked");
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
            boolean installed = data.contains("building");
            if (installed) {
                for (var station : plan.chests()) {
                    if (!SiteClearance.clear(worker, data, origin.offset(station.offset()))) return true;
                }
                if (!SiteClearance.clear(worker, data, origin.offset(plan.table().offset()))) return true;
            }
            if (installed && !new HouseSites(level, worker, data).install(plan, supplies)) {
                data.putString("blocked", "workstations");
                return true;
            }
            data.putInt("tier", plan.tier());
            data.remove("target");
            data.remove("building");
            data.remove("inspect");
            data.putString("task", "idle");
            return installed;
        }
        var part = plan.parts().get(index);
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return data.contains("building");
        boolean building = data.contains("building");
        var current = level.getBlockState(pos);
        if (building) Activity.set(data, "building");
        if ((!building && part.state().isAir()) || current.is(part.state().getBlock())) {
            data.putInt(building ? "building" : "inspect", index + 1);
            return building;
        }
        if (building && part.state().isAir() && data.contains("differential")
            && (current.is(net.minecraft.world.level.block.Blocks.CHEST) || current.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE))
            && plan.previous().footprint().contains(new Blueprint.Part(part.offset(), current))
            && !Upgrade.to(plan).remove().contains(part.offset())) {
            data.putInt("building", index + 1);
            return true;
        }
        if (building && earth(part, current)) {
            if (!Territory.around(origin).buildFromOutside(worker, origin, pos)) return true;
            WorkAction.look(worker, data, pos);
            long elapsed = data.getLongOr("dig", 0) + ticks;
            data.putLong("dig", elapsed);
            if (elapsed < Math.ceil(30 * current.getDestroySpeed(level, pos)) * 100) return true;
            var dug = new Stock(supplies);
            if (!dug.add(Block.getDrops(current, level, pos, null))) {
                data.putString("blocked", "excavation_full");
                return false;
            }
            if (dug.commit(() -> level.getBlockState(pos) == current && level.setBlock(pos,
                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE))) {
                WorkAction.broken(worker, data, pos, current);
                data.remove("dig");
            }
            return true;
        }
        if (SiteClearance.vegetation(current) && !SiteClearance.clear(worker, data, pos)) return true;
        if (part.state().isAir() || !current.canBeReplaced() || !level.getFluidState(pos).isEmpty()) {
            data.putString("blocked", "occupied");
            return false;
        }
        if (part.upper() && !level.getBlockState(pos.below()).is(part.state().getBlock())) {
            data.putInt(building ? "building" : "inspect", 0);
            return true;
        }
        var stock = new Stock(supplies);
        if (part.materials().stream().anyMatch(item -> !stock.take(item.getItem(), item.getCount()))) {
            data.putString("blocked", "materials");
            return false;
        }
        if (!Territory.around(origin).buildFromOutside(worker, origin, pos)) return true;
        WorkAction.look(worker, data, pos);
        Activity.set(data, building ? "building" : "repairing");
        data.putString("task", building ? "build" : "repair");
        WorkDisplay.show(worker, new net.minecraft.world.item.ItemStack(part.state().getBlock()));
        long time = data.getLongOr("place", 0) + ticks;
        data.putLong("place", time);
        if (time < 1000) return true;
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        if (stock.commit(() -> level.getBlockState(pos) == current && level.setBlock(pos, part.state(), flags))) {
            if (part.state().getBlock() instanceof net.minecraft.world.level.block.SignBlock) HouseSign.write(level, pos, plan.tier());
            if (!data.getBooleanOr("replay", false)) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            data.remove("place");
            data.remove("blocked");
            data.putInt(building ? "building" : "inspect", index + 1);
        }
        return true;
    }
}
