package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Соединяет расписание новых профессий с участком, жильём и рабочим циклом. */
record TradeResident(Villager worker, ServerLevel level, CompoundTag data, Trade trade) {
    void tick(Plots plots) {
        data.putString("trade", trade.id());
        Workplace.remember(worker, level, data);
        Routine.profile(worker, data);
        Worker.prepareMovement(worker, level, data);
        Resting.syncBed(worker, level, data);
        if (Worker.recovering(worker, level, data) || Worker.greeting(worker, level, data)
            || Worker.dangerOrMeal(worker, level, data, plots)) return;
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
        if (!Routine.working(worker, level, data)) return;
        if (tier == 0) {
            if (foundation && !new MinerWorkshop(worker, level, data).bootstrap()) work(plots);
            return;
        }
        if (trade == Trade.MINER && new MinerWorkshop(worker, level, data).produce()) return;
        if (unload()) return;
        work(plots);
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
        var direction = plan.rotation().rotate(trade == Trade.MINER ? Direction.SOUTH : Direction.NORTH);
        var outside = entrance.relative(direction);
        while (home.overlaps(outside.getX(), outside.getZ(), outside.getX(), outside.getZ())) outside = outside.relative(direction);
        if (level.isLoaded(outside)) Territory.around(origin).approach(worker, outside, .8);
    }

    private void work(Plots plots) {
        var area = plots.tradePlots().work(worker.getUUID());
        if (area == null) {
            lookForWork(plots);
            return;
        }
        if (!Territory.enter(worker, level, area.offset(7, 0, 7))) return;
        if (trade == Trade.MINER) new Quarry(worker, level, data, area).advance();
        else new WheatField(worker, level, data, area).advance();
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
        var shift = Territory.spiral(BlockPos.ZERO, cursor);
        int x = (home.getX() & ~15) + 16 * shift.getX();
        int z = (home.getZ() & ~15) + 16 * shift.getZ();
        if (!level.hasChunkAt(x, z)) return;
        int y = Territory.surface(level, x + 7, z + 7).getY();
        var corner = new BlockPos(x, y, z);
        if (trade == Trade.WHEAT_FARMER && !WheatField.suitable(level, corner)) return;
        if (trade == Trade.MINER && (y - 12 < level.getMinY() || !Access.stand(level, corner.offset(2, 0, 7)))) return;
        plots.tradePlots().reserve(worker.getUUID(), level, plots, corner);
    }

    private boolean unload() {
        var bag = worker.getInventory();
        var stores = HouseSites.stores(data);
        if (!bag.hasAnyMatching(stack -> !stack.isEmpty() && bag.countItem(stack.getItem()) > keep(stack))) return false;
        var storage = new PersonalStorage(level, worker);
        for (var pos : stores) {
            var chest = storage.at(pos);
            if (chest == null || !Stock.canDeposit(chest, bag, this::keep)) continue;
            if (!data.contains("tradeUnload") && !bag.hasAnyMatching(s -> s.getCount() >= 32)
                && emptySlots() > 2 && bag.countItem(Items.WHEAT) < 16) return false;
            data.putBoolean("tradeUnload", true);
            Activity.set(data, "depositing");
            if (!Territory.enter(worker, level, pos)) return true;
            if (!Access.chest(worker, data, pos, 1)) return !data.contains("unreachable");
            new Stock(chest).deposit(bag, this::keep);
            data.remove("tradeUnload");
            return true;
        }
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
            if (stack.is(Items.WHEAT_SEEDS)) return 16;
            if (stack.is(Items.DIRT)) return 8;
            return stack.is(Items.WOODEN_HOE) ? 1 : 0;
        }
        if (Quarry.pick(stack) || stack.is(Items.WOODEN_SWORD)) return 1;
        if (stack.is(Items.COBBLESTONE)) return 16;
        return stack.is(Items.COBBLESTONE_STAIRS) ? 8 : 0;
    }
}
