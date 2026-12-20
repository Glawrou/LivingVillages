package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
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
        if (trade == Trade.WHEAT_FARMER || next <= 1 || Quarry.rank(worker) >= Equipment.requiredRank(next))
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
        var outside = origin.offset(plan.entry().getX(), 0, -2);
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
        if (worker.tickCount % 5 != 0) return false;
        if (plots.tradePlots().inherit(level, worker, data, trade)) return true;
        Activity.set(data, "searching");
        var site = plots.tradePlots().home(worker.getUUID());
        if (site == null) {
            var start = BlockPos.of(data.getLongOr("tradeStart", data.getLongOr("bench", worker.blockPosition().asLong())));
            data.putLong("tradeStart", start.asLong());
            String village = plots.villages().nearestVillage(start);
            var preferred = village == null ? start : plots.villages().outskirts(village, start, trade == Trade.MINER ? 6 : 12);
            int cursor = Math.floorMod(data.getIntOr("tradeSite", 0), 289);
            data.putInt("tradeSite", cursor + 1);
            var direction = Territory.spiral(BlockPos.ZERO, cursor);
            int x = preferred.getX() + direction.getX() * 3 - trade.width() / 2;
            int z = preferred.getZ() + direction.getZ() * 3 - trade.width() / 2;
            var center = new BlockPos(x + trade.width() / 2, start.getY(), z + trade.width() / 2);
            if (!level.isLoaded(center)) return false;
            var floor = Territory.surface(level, center.getX(), center.getZ());
            var origin = new BlockPos(x, floor.getY(), z);
            site = new TradePlots.Home(origin, trade.width());
            if (!flat(site) || !plots.tradePlots().reserveHome(worker.getUUID(), level, plots, site)) return false;
        }
        data.putLong("plot", site.origin().asLong());
        plots.villages().joinTrade(level, BlockPos.of(data.getLongOr("tradeStart", site.origin().asLong())), data);
        return true;
    }

    private boolean flat(TradePlots.Home site) {
        var origin = site.origin();
        for (int z = 0; z < site.width(); z += 2) {
            for (int x = 0; x < site.width(); x += 2) {
                var pos = origin.offset(x, 0, z);
                if (!Territory.replaceable(level, pos) || !level.isLoaded(pos.above())
                    || !Territory.replaceable(level, pos.above())) return false;
                var soil = level.getBlockState(pos.below());
                if (!(soil.is(BlockTags.DIRT) || soil.is(BlockTags.SAND) || soil.is(BlockTags.BASE_STONE_OVERWORLD)
                    || soil.is(Blocks.SANDSTONE))) return false;
            }
        }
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
        if (trade == Trade.WHEAT_FARMER && !fieldTerrain(corner)) return;
        if (trade == Trade.MINER && (y - 12 < level.getMinY() || !Access.stand(level, corner.offset(2, 0, 7)))) return;
        plots.tradePlots().reserve(worker.getUUID(), level, plots, corner);
    }

    private boolean fieldTerrain(BlockPos corner) {
        for (int z = 3; z < 12; z++) {
            for (int x = 3; x < 12; x++) {
                var pos = corner.offset(x, 0, z);
                if (!level.isLoaded(pos) || !level.getBlockState(pos).getFluidState().isEmpty()) return false;
                if (Math.abs(Territory.surface(level, pos.getX(), pos.getZ()).getY() - pos.getY()) > 1) return false;
                if (!level.getBlockState(pos.below(2)).is(BlockTags.DIRT)) return false;
            }
        }
        return true;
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
