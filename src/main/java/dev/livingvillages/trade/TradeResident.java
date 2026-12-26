package dev.livingvillages.trade;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.math.geometry.SquareSpiral;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.RouteCooldown;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.Workplace;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyVisits;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import dev.livingvillages.workstation.Workstations;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/// Соединяет расписание новых профессий с участком, жильём и рабочим циклом.
/// @param worker Житель, выполняющий работу.
/// @param level Серверное измерение.
/// @param data Сохраняемое состояние жителя.
/// @param trade Профессия работника.
public record TradeResident(Villager worker, ServerLevel level, CompoundTag data, Trade trade) {
    /// Обрабатывает текущий серверный такт ремесленника с учётом поселения, сна и работы.
    /// @param plots Реестр участков измерения.
    public void tick(Plots plots) {
        data.putString("trade", trade.id());
        Workplace.remember(worker, level, data);
        Routine.profile(worker, data);
        Worker.prepareMovement(worker, level, data);
        Resting.syncBed(worker, level, data);
        if (worker.tickCount % 20 == 0) maintainGrass(plots.tradePlots());
        if (Worker.recovering(worker, level, data) || Worker.outsideWork(worker, level, data, plots)) return;
        if (SupplyVisits.escort(worker, level, data)) return;
        if (!data.contains("plot") && !lookForHouse(plots)) return;
        var village = plots.villages();
        int tier = data.getIntOr("tier", 0);
        boolean foundation = trade == Trade.MINER && !village.hasHouses(data.getStringOr("village", ""));
        int next = trade.next(tier);
        if (tier > 0 && !Workstations.woodenTrade(data)) TradeOrders.offer(data, tier, false);
        else if (trade == Trade.WHEAT_FARMER || next <= 1 || Quarry.rank(worker) >= Equipment.requiredRank(next))
            TradeOrders.offer(data, next, foundation);
        if (trade == Trade.MINER && TradeOrders.advance(worker, level, data)) return;
        if (data.getCompoundOrEmpty("tradeProject").contains("phase")) {
            stayOutside(plots);
            return;
        }
        if (tier > 0 && requestSupplies(plots)) return;
        if (!Routine.workShift(worker, level, data, plots)) return;
        if (tier == 0) {
            if (foundation && !new MinerWorkshop(worker, level, data).bootstrap()) work(plots);
            return;
        }
        if (unload()) return;
        if (trade == Trade.MINER ? new MinerWorkshop(worker, level, data).produce()
            : new WheatWorkshop(worker, level, data).produce()) return;
        work(plots);
    }

    private void maintainGrass(TradePlots plots) {
        var owner = worker.getUUID();
        var areas = new java.util.ArrayList<TradePlots.Home>();
        var home = plots.home(owner);
        if (home != null && data.getIntOr("tier", 0) > 0) areas.add(home);
        for (var field : plots.fields(owner)) areas.add(new TradePlots.Home(field, WheatField.WIDTH));
        var quarry = plots.work(owner);
        if (quarry != null) areas.add(new TradePlots.Home(quarry, TradePlots.SIZE));
        SiteClearance.maintainGrass(level, data, areas);
    }

    private boolean requestSupplies(Plots plots) {
        if (Routine.bedtime(worker, level, data)) return false;
        var bag = worker.getInventory();
        if (trade == Trade.WHEAT_FARMER) {
            if (Equipment.HandTool.HOE.rank(bag) < 0)
                return SupplyVisits.requestTool(worker, level, data, Equipment.HandTool.HOE.items());
            var fence = Wood.of(data).block("fence").asItem();
            return bag.countItem(fence) == 0 && WheatFields.needsFences(plots, worker, data)
                && SupplyVisits.requestFromLumberjack(worker, level, data, fence, 16);
        }
        if (Quarry.rank(worker) < 0 && SupplyVisits.requestTool(worker, level, data, Equipment.HandTool.PICK.items())) return true;
        if (!bag.hasAnyMatching(Quarry::shovel)
            && SupplyVisits.requestTool(worker, level, data, Equipment.HandTool.SHOVEL.items())) return true;
        var quarry = plots.tradePlots().work(worker.getUUID());
        if (quarry == null) return false;
        var excavation = new Quarry(worker, level, data, quarry);
        if (Quarry.rank(worker) >= 0 && SupplyVisits.requestTool(worker, level, data, excavation.suitablePicks())) return true;
        return excavation.needsStairSupplies() && SupplyVisits.request(worker, level, data, Wood.of(data).block("stairs").asItem(), 4);
    }

    private void stayOutside(Plots plots) {
        var home = plots.tradePlots().home(worker.getUUID());
        if (home == null) return;
        Resting.wake(worker, data);
        var origin = home.origin();
        var feet = worker.blockPosition();
        if (!home.overlaps(feet.getX(), feet.getZ(), feet.getX(), feet.getZ())) return;
        var plan = Blueprint.series(data).at(Math.max(1, data.getIntOr("tier", 0)));
        var entrance = origin.offset(plan.entry());
        var door = level.getBlockState(entrance);
        if (door.getBlock() instanceof net.minecraft.world.level.block.DoorBlock block && !block.isOpen(door)
            && entrance.distToCenterSqr(worker.position()) < 4) {
            block.setOpen(worker, level, door, entrance, true);
            data.putLong("opened", entrance.asLong());
            data.putLong("doorGrace", level.getGameTime() + 10);
        }
        Activity.set(data, "walking");
        var outside = TradeHousing.frontExit(home, plan);
        if (level.isLoaded(outside)) Territory.around(origin).approach(worker, outside, .8);
    }

    private void work(Plots plots) {
        if (trade == Trade.WHEAT_FARMER) {
            new WheatFields(worker, level, data, plots).advance();
            return;
        }
        var area = plots.tradePlots().work(worker.getUUID());
        if (area == null) {
            lookForWork(plots);
            return;
        }
        if (!Territory.enter(worker, level, area.offset(7, 0, 7))) {
            Activity.set(data, "walking");
            return;
        }
        new Quarry(worker, level, data, area).advance();
    }

    private boolean lookForHouse(Plots plots) {
        Activity.set(data, "searching");
        if (worker.tickCount % 5 != 0) return false;
        if (plots.tradePlots().inherit(level, worker, data, trade)) return true;
        var site = plots.tradePlots().home(worker.getUUID());
        if (site == null) {
            var start = BlockPos.of(data.getLongOr("tradeStart", data.getLongOr("bench", worker.blockPosition().asLong())));
            data.putLong("tradeStart", start.asLong());
            String village = plots.villages().nearestVillage(start);
            if (village != null && plots.tradePlots().projects(village).stream()
                .anyMatch(order -> Trade.of(order.data()) == trade)) return false;
            int cursor = data.getIntOr("tradeSite", 0);
            data.putInt("tradeSite", cursor + 1);
            site = TradeHousing.findSite(level, plots.villages(), village, trade, start, cursor, worker.getUUID());
            if (site == null) return false;
            var candidate = data.copy();
            if (village != null) plots.villages().prepareTrade(village, candidate);
            if (!TradeHousing.reserveSite(level, plots, worker, worker.getUUID(), site, candidate, trade, village, false)) return false;
            data.putInt("rotation", candidate.getIntOr("rotation", 0));
        }
        data.putLong("plot", site.origin().asLong());
        plots.villages().joinTrade(level, BlockPos.of(data.getLongOr("tradeStart", site.origin().asLong())), data);
        return true;
    }

    private void lookForWork(Plots plots) {
        if (worker.tickCount % 10 != 0) return;
        var home = PlotLayout.of(data).origin();
        int cursor = Math.floorMod(data.getIntOr("workSite", 1), 25);
        data.putInt("workSite", cursor + 1);
        var shift = SquareSpiral.offset(Math.max(0, cursor));
        int x = (home.getX() & ~15) + 16 * shift.x();
        int z = (home.getZ() & ~15) + 16 * shift.y();
        if (!level.hasChunkAt(x, z)) return;
        int y = TerrainSurface.above(level, x + 7, z + 7).getY();
        var corner = new BlockPos(x, y, z);
        if (!Quarry.suitable(level, corner)) return;
        plots.tradePlots().reserve(worker.getUUID(), level, plots, corner);
    }

    private boolean unload() {
        var bag = worker.getInventory();
        var stores = HouseSites.stores(data);
        if (!bag.hasAnyMatching(stack -> !stack.isEmpty() && bag.countItem(stack.getItem()) > keep(stack))) return false;
        if (!data.contains("tradeUnload") && !bag.hasAnyMatching(s -> s.getCount() >= 32)
            && emptySlots() > 2 && bag.countItem(Items.WHEAT) < 16) return false;
        var storage = new PersonalStorage(level, worker);
        var routes = new RouteCooldown(data, "tradeUnloadRoutes", level.getGameTime());
        for (var pos : stores) {
            if (!routes.allows(pos) || storage.inUse(pos)) continue;
            var chest = storage.at(pos);
            if (chest == null || !Stock.canDeposit(chest, bag, this::keep)) continue;
            data.putBoolean("tradeUnload", true);
            Activity.set(data, "depositing");
            if (!Territory.enter(worker, level, pos)) return true;
            if (!Access.chest(worker, data, pos, 1)) {
                if (data.getLongOr("unreachable", Long.MIN_VALUE) != pos.asLong()) return true;
                routes.defer(pos);
                continue;
            }
            new Stock(chest).deposit(bag, this::keep);
            data.remove("tradeUnload");
            return true;
        }
        data.remove("tradeUnload");
        return false;
    }

    private int emptySlots() {
        var bag = worker.getInventory();
        int free = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).isEmpty()) free++;
        return free;
    }

    private int keep(ItemStack stack) {
        if (stack.is(Items.APPLE)) return 3;
        if (trade == Trade.WHEAT_FARMER) {
            if (stack.is(Items.DIRT)) return 8;
            if (stack.is(Items.STRAW_BED)) return Integer.MAX_VALUE;
            if (stack.is(Wood.of(data).block("fence").asItem())) return 32;
            return Equipment.HandTool.HOE.accepts(stack) ? 1 : 0;
        }
        if (Quarry.pick(stack) || Quarry.shovel(stack) || stack.is(Items.WOODEN_SWORD)) return 1;
        if (stack.is(Items.FURNACE)) return 1;
        if (stack.is(Items.COBBLESTONE)) return 16;
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem item
            && item.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.STAIRS) ? 8 : 0;
    }
}
