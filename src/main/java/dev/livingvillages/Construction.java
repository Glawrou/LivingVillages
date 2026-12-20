package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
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
        plan = Blueprint.series(data).at(Blueprint.constructionTier(data));
    }

    Map<net.minecraft.world.item.Item, Integer> bill() {
        return plan.bill();
    }

    private static boolean excavatable(Blueprint.Part part, BlockState state) {
        if (part.offset().getY() >= 0 || state.hasBlockEntity() || !state.getFluidState().isEmpty()) return false;
        return state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(Tags.BlockItems.ORES.block()) || state.is(Blocks.RAW_COPPER_BLOCK)
            || state.is(Blocks.RAW_IRON_BLOCK) || state.is(Blocks.RAW_GOLD_BLOCK)
            || state.is(Blocks.GRAVEL) || state.is(BlockTags.SAND) || state.is(Blocks.CLAY)
            || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
            || state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK) || state.is(Blocks.POINTED_DRIPSTONE)
            || state.is(Blocks.SMOOTH_BASALT) || state.is(Blocks.END_STONE);
    }

    private boolean ready() {
        if (Equipment.nextTier(data) != 1) return false;
        for (var item : plan.bill().entrySet()) {
            if (Furnishings.count(supplies, item.getKey()) < item.getValue()) {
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
                if (!level.isLoaded(pos) || !part.matches(level.getBlockState(pos))) {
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
                || !(SiteClearance.vegetation(level.getBlockState(pos)) || excavatable(part, level.getBlockState(pos)))) {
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
        if (data.contains("building") && !SiteClearance.clearGrass(worker, data, origin)) return true;
        int index = data.getIntOr("building", data.getIntOr("inspect", 0));
        if (index >= plan.parts().size()) {
            boolean installed = data.contains("building");
            if (installed) {
                for (var station : plan.chests()) {
                    if (!SiteClearance.clear(worker, data, origin.offset(station.offset()))) return true;
                }
                if (!SiteClearance.clear(worker, data, origin.offset(plan.table().offset()))) return true;
            }
            if (installed && !new HouseSites(level, worker, data).install(plan, supplies, ticks)) {
                if (!Activity.action(data).endsWith("_chest")) data.putString("blocked", "workstations");
                return true;
            }
            data.putInt("tier", plan.tier());
            data.remove("grassIndex");
            Plots.of(level).villages().synchronize(level, worker.getUUID(), data);
            data.remove("target");
            data.remove("building");
            data.remove("inspect");
            data.remove("blocked");
            data.putString("task", "idle");
            return installed;
        }
        var part = plan.parts().get(index);
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return data.contains("building");
        boolean building = data.contains("building");
        var current = level.getBlockState(pos);
        var desired = Furnishings.colored(part.state(), data.getStringOr("villageColor", ""));
        if (part.matches(current) && current.getBlock() != desired.getBlock() && Furnishings.matches(part.state(), current)) {
            if (!level.setBlock(pos, desired.getBlock().withPropertiesOf(current),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS)) return false;
        }
        if (building) Activity.set(data, "building");
        if ((!building && part.state().isAir()) || part.matches(current)) {
            Furnishings.applyBanner(level, pos, data.getStringOr("village", ""));
            data.putInt(building ? "building" : "inspect", index + 1);
            return building;
        }
        if (current.getBlock() instanceof GuardPost && part.state().getBlock() == current.getBlock()) {
            Activity.set(data, "repairing");
            if (Territory.around(origin).approachBlock(worker, origin, pos) && level.getBlockState(pos) == current
                && level.setBlockAndUpdate(pos, part.state())) data.putInt(building ? "building" : "inspect", index + 1);
            return true;
        }
        if (building && part.state().isAir() && data.contains("differential")
            && (current.is(net.minecraft.world.level.block.Blocks.CHEST) || current.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE))
            && plan.previous().footprint().contains(new Blueprint.Part(part.offset(), current))
            && !Upgrade.to(plan).remove().contains(part.offset())) {
            data.putInt("building", index + 1);
            return true;
        }
        if (building && excavatable(part, current)) {
            if (!Territory.around(origin).approachBlock(worker, origin, pos)) return true;
            var removal = new BlockRemoval(worker, data, pos, current);
            if (!removal.ready("dig", ticks, removal.duration(net.minecraft.world.item.ItemStack.EMPTY))) return true;
            var result = removal.clearBasement(supplies, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (result == BlockRemoval.Result.REMOVED) data.remove("dig");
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
        if (!Territory.around(origin).approachBlock(worker, origin, pos)) return true;
        Activity.set(data, building ? "building" : "repairing");
        data.putString("task", building ? "build" : "repair");
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        if (stock.commit(() -> level.getBlockState(pos) == current && BlockPlacement.place(worker, data, pos, desired, flags, ticks))) {
            if (part.state().getBlock() instanceof net.minecraft.world.level.block.SignBlock) HouseSign.write(level, pos, plan.tier());
            Furnishings.applyBanner(level, pos, data.getStringOr("village", ""));
            data.remove("blocked");
            data.putInt(building ? "building" : "inspect", index + 1);
        }
        return true;
    }
}
