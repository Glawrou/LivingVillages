package dev.livingvillages.trade;

import dev.livingvillages.math.geometry.bounds.Bounds2Int;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.TradeHouseWork;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.math.geometry.SquareSpiral;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.ForestrySite;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.SiteTrees;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import dev.livingvillages.village.Villages;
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

/// Подбирает участки для заказов деревни и заселяет готовые дома.
public final class TradeHousing {
    static void plan(Villager builder, ServerLevel level, CompoundTag action, Set<Trade> residentOrders) {
        var plots = Plots.of(level);
        var village = action.getStringOr("village", "");
        plots.villages().planNetwork(level, plots, village);
        var orders = plots.tradePlots().projects(village);
        var anchor = BlockPos.of(action.getLongOr("plot", builder.blockPosition().asLong()));
        for (var trade : Trade.values()) {
            if (residentOrders.contains(trade) || plots.villages().hasTradeHouse(village, trade)
                || orders.stream().anyMatch(order -> Trade.of(order.data()) == trade)) continue;
            var key = "tradeSite_" + trade.id();
            var id = UUID.randomUUID();
            int attempts = trade == Trade.WHEAT_FARMER ? 8 : 4;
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
        int offset = trade.width() / 2;
        var roads = village == null ? List.<BlockPos>of() : villages.roadsNear(village, preferred);
        BlockPos corner;
        if (roads.isEmpty()) {
            if (wheat || village != null && villages.hasHouses(village)) return null;
            var direction = SquareSpiral.offset(Math.floorMod(cursor, 289));
            corner = PlotLayout.sectorCorner(preferred.offset(direction.x() * PlotLayout.CELL - offset, 0,
                direction.y() * PlotLayout.CELL - offset));
        } else {
            corner = roadside(roads, trade.width(), cursor);
        }
        var center = corner.offset(offset, 0, offset);
        if (!level.isLoaded(center)) return null;
        var floor = Groundwork.ground(level, center, start);
        var site = new TradePlots.Home(corner.atY(floor.getY()), trade.width());
        if (village != null && villages.hasHouses(village) && !villages.tradeOutskirts(village, center)
            || wheat && !villages.roomForWheatHouse(village, site)) return null;
        return site.loaded(level) && flat(level, site, plotId) ? site : null;
    }

    private static BlockPos roadside(List<BlockPos> roads, int width, int cursor) {
        int shifts = width / PlotLayout.CELL;
        int candidate = Math.floorMod(cursor, roads.size() * 4 * shifts);
        var road = roads.get(candidate / (4 * shifts));
        int shift = candidate % shifts * PlotLayout.CELL;
        return switch (candidate / shifts % 4) {
            case 0 -> road.offset(-shift, 0, -width);
            case 1 -> road.offset(-shift, 0, PlotLayout.CELL);
            case 2 -> road.offset(-width, 0, -shift);
            default -> road.offset(PlotLayout.CELL, 0, -shift);
        };
    }

    static boolean reserveSite(ServerLevel level, Plots plots, Villager builder, UUID id, TradePlots.Home site,
            CompoundTag data, Trade trade, String village, boolean checkBlueprint) {
        data.putLong("plot", site.origin().asLong());
        if (village == null || !plots.villages().hasHouses(village)) {
            return (!checkBlueprint || readySite(level, builder, id, data))
                && plots.tradePlots().reserveHome(id, level, plots, site);
        }
        var villages = plots.villages();
        var lumberjack = villages.nearestLumberjackLot(village, site.origin());
        for (var rotation : Rotation.values()) {
            data.putInt("rotation", rotation.ordinal());
            var plan = Blueprint.series(data).at(1);
            if (!villages.roadFrontage(village, frontExit(site, plan)) || checkBlueprint && !readySite(level, builder, id, data)) continue;
            var fields = trade == Trade.WHEAT_FARMER ? WheatFields.around(level, plots, id, site, List.of(), field -> true) : List.<BlockPos>of();
            if (trade == Trade.WHEAT_FARMER && (fields.size() < WheatFields.COUNT || lumberjack != null
                && !ForestrySite.preservesPlanting(level, plots, lumberjack, Wood.of(data), pos ->
                    covers(site, pos) || fields.stream().anyMatch(field -> covers(WheatFields.enclosure(field), pos))))) continue;
            if (!plots.tradePlots().reserveHome(id, level, plots, site)) continue;
            if (!fields.isEmpty()) plots.tradePlots().saveFields(id, fields);
            data.putBoolean("connectedSite", true);
            return true;
        }
        return false;
    }

    private static boolean readySite(ServerLevel level, Villager builder, UUID id, CompoundTag data) {
        return new TradeHouseWork(level, new TradePlots.Project(id, data), builder).siteReady();
    }

    /// Находит наружную клетку перед входной дверью ремесленного дома.
    /// @param site Обследуемый участок.
    /// @param plan Чертёж дома в выбранном повороте.
    /// @return Позиция ног перед дверью в блоках.
    public static BlockPos frontExit(TradePlots.Home site, Blueprint plan) {
        return roadExit(site, site.origin().offset(plan.entry()), plan.front());
    }

    static BlockPos roadExit(TradePlots.Home site, BlockPos pos, Direction direction) {
        while (overlapsRoadSector(site, PlotLayout.sectorCorner(pos))) pos = pos.relative(direction);
        return pos;
    }

    private static boolean overlapsRoadSector(TradePlots.Home site, BlockPos corner) {
        var end = PlotLayout.sectorEnd(corner);
        return site.overlaps(corner.getX(), corner.getZ(), end.getX(), end.getZ());
    }

    private static boolean covers(TradePlots.Home site, BlockPos pos) {
        return site.overlaps(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
    }

    private static boolean flat(ServerLevel level, TradePlots.Home site, UUID plotId) {
        var origin = site.origin();
        var bounds = PlotLayout.squareFootprint(origin, site.width());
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

    private static boolean clearable(ServerLevel level, BlockPos pos, Territory area, Bounds2Int bounds, UUID plotId) {
        return TerrainSurface.replaceable(level, pos) || SiteTrees.clearableLog(level, pos, area, bounds, plotId);
    }

    /// Назначает безработному жителю готовое хозяйство ремесленника.
    /// @param resident Житель, участвующий в операции.
    /// @param level Серверное измерение.
    /// @return true, если житель получил хозяйство.
    public static boolean recruit(Villager resident, ServerLevel level) {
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

    /// Проверяет состояние ожидания дома пшеничника.
    /// @param resident Житель, участвующий в операции.
    /// @return true, если житель ожидает назначения дома.
    public static boolean awaitingWheatHome(Villager resident) {
        return resident.getPersistentData().getCompoundOrEmpty("livingvillages").getBooleanOr("waitingWheatHome", false);
    }

    /// Освобождает устаревшее назначение по строительству.
    /// @param resident Житель, участвующий в операции.
    /// @param level Серверное измерение.
    public static void detachOldOrder(Villager resident, ServerLevel level) {
        var data = Worker.state(resident, level);
        var plots = Plots.of(level).tradePlots();
        var id = resident.getUUID();
        if (plots.home(id) != null) {
            if (data.getIntOr("tier", 0) > 0) {
                plots.vacate(id, data);
                Plots.of(level).villages().registerTradeHouse(level, PlotLayout.of(data).origin(), data, null);
            } else {
                TradeOrders.offer(data, 1, false);
                plots.startProject(id, data.copy());
            }
        }
        resident.getPersistentData().remove("livingvillages");
        resident.getNavigation().stop();
    }
}
