package dev.livingvillages.gametest;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.navigation.road.RoadPlanner;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.trade.Trade;
import dev.livingvillages.trade.TradeHousing;
import dev.livingvillages.trade.WheatField;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/// Проверяет вечерний вход, сон на земляном полу и расчистку травы на участках.
final class TradeHomeTest {
    static void run(GameTestHelper helper) {
        var level = helper.getLevel();
        level.clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), 19000);
        var miner = resident(helper, Trade.MINER, new BlockPos(9, 1, 9));
        var farmer = resident(helper, Trade.WHEAT_FARMER, new BlockPos(30, 1, 12));
        var farmerHome = PlotLayout.of(Worker.state(farmer, level)).origin();
        var field = farmerHome.south(12);
        var quarry = farmerHome.south(24);
        var areas = List.of(new TradePlots.Home(field, WheatField.WIDTH), new TradePlots.Home(quarry, TradePlots.SIZE));
        level.setBlockAndUpdate(field, Blocks.SHORT_GRASS.defaultBlockState());
        level.setBlockAndUpdate(quarry, Blocks.SHORT_GRASS.defaultBlockState());
        var outside = field.west();
        level.setBlockAndUpdate(outside, Blocks.SHORT_GRASS.defaultBlockState());
        for (int i = 0; i < 12; i++) SiteClearance.maintainGrass(level, Worker.state(farmer, level), areas);
        helper.assertTrue(level.isEmptyBlock(field) && level.isEmptyBlock(quarry), "Grass left on a field or quarry");
        helper.assertTrue(level.getBlockState(outside).is(Blocks.SHORT_GRASS)
            && level.getBlockState(field.below()).is(Blocks.GRASS_BLOCK), "Grass cleanup damaged neighboring land or soil");
        helper.succeedWhen(() -> {
            assertAsleep(helper, miner);
            assertAsleep(helper, farmer);
        });
    }

    private static Villager resident(GameTestHelper helper, Trade trade, BlockPos relative) {
        var level = helper.getLevel();
        var origin = PlotLayout.sectorCorner(helper.absolutePos(relative));
        var worker = helper.spawn(EntityTypes.VILLAGER, relative);
        LivingVillages.appoint(worker, trade);
        var data = Worker.state(worker, level);
        data.putString("trade", trade.id());
        data.putLong("plot", origin.asLong());
        data.putInt("tier", 1);
        data.putInt("rotation", 1);
        data.putInt("bedtime", 21);
        data.putInt("wake", 6);
        data.putBoolean("morningShift", true);
        var plan = Blueprint.current(data);
        var parts = new ArrayList<>(plan.parts());
        parts.add(plan.table());
        parts.addAll(plan.chests());
        for (var part : parts) {
            level.setBlock(origin.offset(part.offset()), part.state(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        var door = origin.offset(plan.entry());
        var home = new TradePlots.Home(origin, trade.width());
        var exit = TradeHousing.frontExit(home, plan);
        helper.assertTrue(exit.getX() == origin.getX() + trade.width(),
            "Road exit is on the wrong side of the house");
        var plots = Plots.of(level);
        helper.assertTrue(plots.tradePlots().reserveHome(worker.getUUID(), level, plots, home),
            "Trade home unavailable");
        if (trade == Trade.MINER) {
            var oldRoad = origin.north(PlotLayout.CELL);
            var route = RoadPlanner.connect(level, plots, home, exit, List.of(oldRoad), pos -> true);
            helper.assertTrue(!route.isEmpty() && route.getFirst().equals(PlotLayout.sectorCorner(exit))
                && route.getLast().equals(oldRoad), "Could not connect the miner's front to an existing road");
        }
        worker.setPos(Vec3.atBottomCenterOf(door.relative(Direction.EAST, 2)));
        return worker;
    }

    private static void assertAsleep(GameTestHelper helper, Villager worker) {
        var level = helper.getLevel();
        var data = Worker.state(worker, level);
        helper.assertTrue(worker.getPose() == Pose.SLEEPING && HomeEntry.indoors(level, data, worker.blockPosition()),
            data.getStringOr("trade", "") + " did not sleep indoors at " + worker.blockPosition()
                + ", activity=" + Activity.action(data));
    }
}
