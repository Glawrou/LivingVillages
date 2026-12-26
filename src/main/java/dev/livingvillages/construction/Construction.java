package dev.livingvillages.construction;

import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.guard.GuardPost;
import dev.livingvillages.site.DirtGathering;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import dev.livingvillages.workstation.Workstations;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/// Выполняет строительство и ремонт дома лесоруба по чертежу.
public final class Construction {
    private final BlockPos origin;
    private final CompoundTag data;
    private final ServerLevel level;
    private final Villager worker;
    private final Blueprint plan;
    private final Container supplies;

    /// Подготавливает строительство либо ремонт по текущему чертежу и доступным запасам.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param supplies Контейнер с нужными материалами.
    public Construction(Villager worker, ServerLevel level, CompoundTag data, Container supplies) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        this.supplies = supplies;
        origin = BlockPos.of(data.getLongOr("plot", 0));
        plan = Blueprint.series(data).at(Blueprint.constructionTier(data));
    }

    /// Читает смету текущего чертежа.
    /// @return Соответствие предметов и требуемого количества.
    public Map<net.minecraft.world.item.Item, Integer> bill() {
        return plan.bill();
    }

    private static boolean excavatable(Blueprint.Part part, BlockState state) {
        if (part.offset().getY() >= 0 || state.hasBlockEntity() || !state.getFluidState().isEmpty()) return false;
        return Groundwork.dirtLike(state)
            || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(Tags.BlockItems.ORES.block()) || state.is(Blocks.RAW_COPPER_BLOCK)
            || state.is(Blocks.RAW_IRON_BLOCK) || state.is(Blocks.RAW_GOLD_BLOCK)
            || state.is(Blocks.GRAVEL) || state.is(BlockTags.SAND) || state.is(Blocks.CLAY)
            || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
            || state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK) || state.is(Blocks.POINTED_DRIPSTONE)
            || state.is(Blocks.SMOOTH_BASALT) || state.is(Blocks.END_STONE) || state.is(Blocks.DIRT_PATH);
    }

    private boolean ready() {
        if (Equipment.nextTier(data) != 1) return false;
        if (!hasStarterChests()) {
            data.putString("blocked", "missing chest");
            return false;
        }
        for (var item : plan.bill().entrySet()) {
            if (item.getKey() == Blocks.DIRT.asItem()) continue;
            if (Furnishings.count(supplies, item.getKey()) < item.getValue()) {
                data.putString("blocked", "missing " + item.getKey());
                return false;
            }
        }
        return available(level, origin, data, plan, null);
    }

    private boolean hasStarterChests() {
        return supplies.countItem(Blocks.CHEST.asItem()) >= plan.chests().size() - 1;
    }

    static boolean available(ServerLevel level, BlockPos origin, CompoundTag data, Blueprint next, Blueprint previous) {
        var occupied = new java.util.HashSet<BlockPos>();
        if (previous != null) {
            for (var part : previous.footprint()) {
                if (part.state().isAir() || part.state().is(Blocks.DIRT_PATH)) continue;
                var pos = origin.offset(part.offset());
                if (!level.isLoaded(pos) || !part.matchesExisting(level.getBlockState(pos))) {
                    data.putString("blocked", "repair " + part.offset());
                    return false;
                }
                occupied.add(pos);
            }
        }
        for (var part : next.footprint()) {
            var pos = origin.offset(part.offset());
            if (occupied.contains(pos)) continue;
            if (!level.isLoaded(pos) || !available(level, pos, part)) {
                data.putString("blocked", "occupied " + part.offset());
                return false;
            }
        }
        data.remove("blocked");
        return true;
    }

    private static boolean available(ServerLevel level, BlockPos pos, Blueprint.Part part) {
        var current = level.getBlockState(pos);
        if (part.state().is(Blocks.DIRT_PATH)) return true;
        return current.getFluidState().isEmpty() && (SiteClearance.vegetation(current) || excavatable(part, current));
    }

    /// Продолжает ремонт или строительство дома лесоруба.
    /// @param ticks Длительность в игровых тактах.
    /// @return true, если строительная работа заняла текущий такт.
    public boolean advance(long ticks) {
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
                if (tier == 0 && !data.contains("yardCargo") && !hasStarterChests()) return false;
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
            plan.rememberCatalog(data);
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
        if (part.state().is(Blocks.DIRT_PATH)) {
            boolean needsWork = Roadwork.canShape(level, pos, current);
            if (!needsWork || Roadwork.shape(worker, level, data, origin, pos, ticks))
                data.putInt(building ? "building" : "inspect", index + 1);
            return building || needsWork;
        }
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
            && (current.is(net.minecraft.world.level.block.Blocks.CHEST) || Workstations.lumberjack(current))
            && tier > 0 && Blueprint.current(data).footprint().stream()
                .anyMatch(old -> old.offset().equals(part.offset())
                    && (old.matches(current) || Workstations.lumberjack(old.state()) && Workstations.lumberjack(current)))
            && !Upgrade.between(Blueprint.current(data), plan).remove().contains(part.offset())) {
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
            if (Groundwork.soil(part.state()) && !data.getBooleanOr("replay", false)) {
                DirtGathering.advance(worker, level, data, Territory.around(origin), origin.offset(4, 0, 4), supplies, ticks);
                return true;
            }
            data.putString("blocked", "materials");
            return false;
        }
        if (!Territory.around(origin).approachBlock(worker, origin, pos)) return true;
        Activity.set(data, building ? "building" : "repairing");
        data.putString("task", building ? "build" : "repair");
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        if (stock.commit(() -> level.getBlockState(pos) == current && BlockPlacement.place(worker, data, pos, desired, flags, ticks))) {
            if (Groundwork.soil(part.state())) DirtGathering.finish(data);
            if (part.state().getBlock() instanceof net.minecraft.world.level.block.SignBlock) HouseSign.write(level, pos, plan.tier());
            Furnishings.applyBanner(level, pos, data.getStringOr("village", ""));
            data.remove("blocked");
            data.putInt(building ? "building" : "inspect", index + 1);
        }
        return true;
    }
}
