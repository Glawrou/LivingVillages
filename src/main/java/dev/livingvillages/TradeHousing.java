package dev.livingvillages;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

/** Подбирает участки для заказов деревни и заселяет готовые дома. */
final class TradeHousing {
    static void plan(Villager builder, ServerLevel level, CompoundTag action, Set<Trade> residentOrders) {
        var plots = Plots.of(level);
        var village = action.getStringOr("village", "");
        var orders = plots.tradePlots().projects(village);
        var anchor = BlockPos.of(action.getLongOr("plot", builder.blockPosition().asLong()));
        for (var trade : Trade.values()) {
            if (residentOrders.contains(trade) || plots.villages().hasTradeHouse(village, trade)
                || orders.stream().anyMatch(order -> Trade.of(order.data()) == trade)) continue;
            var key = "tradeSite_" + trade.id();
            var id = UUID.randomUUID();
            int attempts = trade == Trade.WHEAT_FARMER ? 12 : 1;
            for (int i = 0; i < attempts; i++) {
                int cursor = action.getIntOr(key, 0);
                action.putInt(key, cursor + 1);
                var site = findSite(level, plots.villages(), village, trade, anchor, cursor, id);
                if (site == null) continue;
                var data = new CompoundTag();
                data.putString("trade", trade.id());
                plots.villages().prepareTrade(village, data);
                TradeOrders.offer(data, 1, false);
                if (!reserveSite(level, plots, builder, id, site, data, trade, village, true)) continue;
                plots.tradePlots().startProject(id, data);
                break;
            }
        }
    }

    static TradePlots.Home findSite(ServerLevel level, Villages villages, String village, Trade trade,
            BlockPos start, int cursor, UUID plotId) {
        boolean wheat = trade == Trade.WHEAT_FARMER;
        var preferred = village == null ? start : villages.outskirts(village, start, wheat ? 8 : 6);
        var direction = Territory.spiral(BlockPos.ZERO, Math.floorMod(cursor, wheat ? 625 : 289));
        int offset = trade.width() / 2;
        var column = preferred.offset(direction.getX() * PlotLayout.CELL - offset, 0, direction.getZ() * PlotLayout.CELL - offset);
        var corner = PlotLayout.sectorCorner(column);
        var center = corner.offset(offset, 0, offset);
        if (!level.isLoaded(center)) return null;
        var floor = Groundwork.ground(level, center, start);
        var site = new TradePlots.Home(corner.atY(floor.getY()), trade.width());
        if (wheat && (village == null || !villages.tradeOutskirts(village, center)
            || !villages.roomForWheatHouse(village, site))) return null;
        return site.loaded(level) && flat(level, site, plotId) ? site : null;
    }

    static boolean reserveSite(ServerLevel level, Plots plots, Villager builder, UUID id, TradePlots.Home site,
            CompoundTag data, Trade trade, String village, boolean checkBlueprint) {
        data.putLong("plot", site.origin().asLong());
        if (trade != Trade.WHEAT_FARMER) {
            return (!checkBlueprint || readySite(level, builder, id, data))
                && plots.tradePlots().reserveHome(id, level, plots, site);
        }
        var access = plots.villages().lumberjackAccess(village, site.origin());
        if (access == null) return false;
        var source = access.exit();
        var turns = Arrays.stream(Rotation.values()).sorted(Comparator.comparingDouble(
            rotation -> exit(site, PlotLayout.CENTER, rotation).distSqr(source))).toList();
        for (var rotation : turns) {
            data.putInt("rotation", rotation.ordinal());
            if (checkBlueprint && !readySite(level, builder, id, data)) continue;
            var plan = Blueprint.series(data).at(1);
            var road = RoadPlanner.connect(level, plots, site, source, frontExit(site, plan));
            if (road.isEmpty()) continue;
            var field = fieldSite(level, plots, id, site, access, road, Wood.of(data));
            if (field == null || !plots.tradePlots().reserveHome(id, level, plots, site, field)) continue;
            plots.villages().planRoad(village, site.origin(), road);
            data.putBoolean("connectedSite", true);
            return true;
        }
        return false;
    }

    private static boolean readySite(ServerLevel level, Villager builder, UUID id, CompoundTag data) {
        return new TradeHouseWork(level, new TradePlots.Project(id, data), builder).siteReady();
    }

    private static BlockPos frontExit(TradePlots.Home site, Blueprint plan) {
        return roadExit(site, site.origin().offset(plan.entry()), plan.rotation().rotate(Direction.NORTH));
    }

    static BlockPos roadExit(TradePlots.Home site, BlockPos pos, Direction direction) {
        while (overlapsRoadSector(site, PlotLayout.sectorCorner(pos))) pos = pos.relative(direction);
        return pos;
    }

    private static boolean overlapsRoadSector(TradePlots.Home site, BlockPos corner) {
        var end = PlotLayout.sectorEnd(corner);
        return site.overlaps(corner.getX(), corner.getZ(), end.getX(), end.getZ());
    }

    private static BlockPos exit(TradePlots.Home site, int center, Rotation rotation) {
        return site.origin().offset(PlotLayout.rotate(new BlockPos(center, 0, -1), rotation));
    }

    private static BlockPos fieldSite(ServerLevel level, Plots plots, UUID owner, TradePlots.Home site,
            Villages.LumberjackAccess access, List<BlockPos> road, Wood wood) {
        var source = access.exit();
        var home = site.origin().offset(site.width() / 2, 0, site.width() / 2);
        for (int i = 1; i < 25; i++) {
            var step = Territory.spiral(BlockPos.ZERO, i);
            int x = (home.getX() & ~15) + 16 * step.getX();
            int z = (home.getZ() & ~15) + 16 * step.getZ();
            if (!level.hasChunkAt(x, z) || site.overlaps(x, z, x + 15, z + 15)
                || plots.hasHouseIn(x - 5, z - 5, x + 20, z + 20)) continue;
            var center = new BlockPos(x + 7, source.getY(), z + 7);
            if (center.distSqr(source) <= home.atY(source.getY()).distSqr(source)) continue;
            int y = Territory.surface(level, center.getX(), center.getZ()).getY();
            var corner = new BlockPos(x, y, z);
            var field = new TradePlots.Home(corner, 16);
            if (road.stream().anyMatch(sector -> overlapsRoadSector(field, sector))) continue;
            if (!plots.tradePlots().availableWork(owner, level, plots, corner) || !WheatField.suitable(level, corner)) continue;
            if (ForestrySite.preservesPlanting(level, plots, access.lot(), wood, pos ->
                covers(site, pos) || covers(field, pos)
                    || road.stream().anyMatch(sector -> VillageRoads.nearSector(sector, pos, 5)))) return corner;
        }
        return null;
    }

    private static boolean covers(TradePlots.Home site, BlockPos pos) {
        return site.overlaps(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
    }

    private static boolean flat(ServerLevel level, TradePlots.Home site, UUID plotId) {
        var origin = site.origin();
        var bounds = SiteTrees.Bounds.square(origin, site.width());
        var area = Territory.around(origin.offset(site.width() / 2, 0, site.width() / 2));
        for (int z = 0; z < site.width(); z += 2) {
            for (int x = 0; x < site.width(); x += 2) {
                var pos = origin.offset(x, 0, z);
                if (!clearable(level, pos, area, bounds, plotId)
                    || !clearable(level, pos.above(), area, bounds, plotId)) return false;
                var soil = level.getBlockState(pos.below());
                if (!(Groundwork.dirtLike(soil) || soil.is(BlockTags.SAND) || soil.is(BlockTags.BASE_STONE_OVERWORLD)
                    || soil.is(Blocks.SANDSTONE))) return false;
            }
        }
        return true;
    }

    private static boolean clearable(ServerLevel level, BlockPos pos, Territory area, SiteTrees.Bounds bounds, UUID plotId) {
        return Territory.replaceable(level, pos) || SiteTrees.clearableLog(level, pos, area, bounds, plotId);
    }

    static boolean recruit(Villager resident, ServerLevel level) {
        if (resident.isBaby() || resident.isSleeping() || resident.isTrading()
            || !resident.getVillagerData().profession().is(VillagerProfession.NONE)) return false;
        var brain = resident.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.JOB_SITE)
            || brain.hasMemoryValue(MemoryModuleType.POTENTIAL_JOB_SITE)) return false;
        var plots = Plots.of(level).tradePlots();
        var data = new CompoundTag();
        for (var trade : Trade.values()) {
            if (!plots.claimReady(level, resident, data, trade)) continue;
            data.putInt("schema", 1);
            data.putString("biome", level.getBiome(resident.blockPosition()).getRegisteredName());
            resident.getPersistentData().put("livingvillages", data);
            return true;
        }
        return false;
    }

    static boolean awaitingWheatHome(Villager resident) {
        return resident.getPersistentData().getCompoundOrEmpty("livingvillages").getBooleanOr("waitingWheatHome", false);
    }

    static void detachOldOrder(Villager resident, ServerLevel level) {
        var data = Worker.state(resident, level);
        var plots = Plots.of(level).tradePlots();
        var id = resident.getUUID();
        if (plots.home(id) != null) {
            if (data.getIntOr("tier", 0) > 0) {
                plots.vacate(id, data);
                Plots.of(level).villages().registerTradeHouse(PlotLayout.of(data).origin(), data, null);
            } else {
                TradeOrders.offer(data, 1, false);
                plots.startProject(id, data.copy());
            }
        }
        resident.getPersistentData().remove("livingvillages");
        resident.getNavigation().stop();
    }
}
