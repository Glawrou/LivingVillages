package dev.livingvillages.gametest;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.construction.Rebuild;
import dev.livingvillages.construction.TemporaryStorage;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;

final class Scenarios {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    static void run(GameTestHelper helper, String scenario) {
        var level = helper.getLevel();
        level.clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), 3200);
        for (int x = 0; x < 48; x++) {
            for (int z = 0; z < 48; z++) helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
        }
        switch (scenario) {
            case "catalog", "supply" -> new CatalogTest(helper).run(scenario.equals("supply"));
            case "absence" -> new AbsenceTest(helper).run();
            case "daily" -> DailyTest.run(helper);
            case "tradehomes" -> TradeHomeTest.run(helper);
            case "voice" -> ResidentVoiceTest.run(helper);
            case "capacity" -> capacity(helper);
            case "terrain" -> terrain(helper);
            case "profile" -> measure(helper, new ArrayList<>(), 1);
            case "cycle", "cycle0", "cycle1", "cycle2", "cycle3" -> cycle(helper, scenario);
            case "checkpoint", "resume" -> RestartTest.run(helper, scenario.equals("resume"));
            default -> helper.fail("Unknown scenario");
        }
    }

    private static void capacity(GameTestHelper helper) {
        var level = helper.getLevel();
        var plot = helper.absolutePos(new BlockPos(16, 1, 16));
        var worker = helper.spawn(EntityTypes.VILLAGER, 17, 1, 26);
        var data = Worker.state(worker, level);
        data.putLong("plot", plot.asLong());
        data.putInt("tier", 1);
        data.putInt("axe", 2);
        helper.assertTrue(Plots.of(level).reserve(worker.getUUID(), plot), "Plot unavailable");
        for (var part : Blueprint.current(data).footprint()) {
            level.setBlock(plot.offset(part.offset()), part.state(),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
        }
        var chest = new net.minecraft.world.SimpleContainer(27);
        var plan = Blueprint.get(2, new Wood("oak"), 0);
        for (var e : plan.bill().entrySet()) {
            for (int i = 0; i < e.getValue(); i++) chest.addItem(new net.minecraft.world.item.ItemStack(e.getKey()));
        }
        chest.addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS, 16));
        chest.addItem(new net.minecraft.world.item.ItemStack(Blocks.CHEST));
        var rebuild = new Rebuild(worker, level, data, chest);
        helper.assertTrue(rebuild.advance(2000) && TemporaryStorage.count(data) == 2, "Initial capacity");
        var store = new TemporaryStorage(worker, level, data);
        var boxes = store.contents();
        for (int i = 0; i < 54; i++) boxes.setItem(i, new net.minecraft.world.item.ItemStack(Blocks.STONE, 64));
        rebuild.advance(2000);
        helper.assertTrue(TemporaryStorage.count(data) == 2 && "storage_materials".equals(data.getStringOr("blocked", "")),
            "Spent reserved materials");
        chest.addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS, 8));
        rebuild.advance(2000);
        helper.assertTrue(TemporaryStorage.count(data) == 3 && store.contents().getContainerSize() == 81, "No expansion");
        helper.assertTrue(store.contents().countItem(Blocks.STONE.asItem()) == 54 * 64
            && chest.countItem(Blocks.OAK_PLANKS.asItem()) == plan.bill().get(Blocks.OAK_PLANKS.asItem()), "Lost stacks");
        var destination = new net.minecraft.world.SimpleContainer(27);
        store.recover(destination, store.contents());
        helper.assertTrue(TemporaryStorage.count(data) == 3 && destination.countItem(Blocks.STONE.asItem()) == 27 * 64
            && store.contents().countItem(Blocks.STONE.asItem()) == 27 * 64, "Overflow lost");
        var second = new net.minecraft.world.SimpleContainer(30);
        for (int i = 0; i < 3; i++) store.recover(second, store.contents());
        helper.assertTrue(TemporaryStorage.count(data) == 0 && second.countItem(Blocks.CHEST.asItem()) == 3
            && second.countItem(Blocks.STONE.asItem()) == 27 * 64, "Cleanup lost materials");
        helper.succeed();
    }

    private static void terrain(GameTestHelper helper) {
        var level = helper.getLevel();
        var plot = helper.absolutePos(new BlockPos(16, 2, 16));
        var cut = plot.offset(4, 0, 4);
        var fill = plot.offset(6, -1, 4);
        var bench = plot.offset(1, 0, 10);
        for (int x = 0; x < 12; x++) {
            for (int z = 0; z <= 12; z++) helper.setBlock(16 + x, 1, 15 + z, Blocks.DIRT);
        }
        level.setBlockAndUpdate(fill, Blocks.AIR.defaultBlockState());
        helper.assertTrue(Groundwork.inspect(level, plot, bench, 0) == null, "Free fill");
        level.setBlockAndUpdate(cut, Blocks.GRASS_BLOCK.defaultBlockState());
        var plan = Groundwork.inspect(level, plot, bench, 0);
        helper.assertTrue(plan != null && plan.cost() == 2, "Wrong earthwork cost");
        var worker = helper.spawn(EntityTypes.VILLAGER, 21, 2, 20);
        var data = Worker.state(worker, level);
        data.putLong("plot", plot.asLong());
        plan.save(level, bench, data);
        helper.assertTrue(Plots.of(level).reserve(worker.getUUID(), plot), "Plot already occupied");
        level.setBlockAndUpdate(cut, Blocks.CHEST.defaultBlockState());
        Worker.economy(worker, level, data, 3000);
        helper.assertTrue(level.getBlockState(cut).is(Blocks.CHEST) && worker.getInventory().isEmpty(), "Foreign block changed");
        level.setBlockAndUpdate(cut, Blocks.GRASS_BLOCK.defaultBlockState());
        Worker.economy(worker, level, data, 3000);
        helper.assertTrue(worker.getInventory().countItem(Blocks.DIRT.asItem()) == 1, "Missing soil");
        var restored = data.copy();
        for (int i = 0; i < 10; i++) Worker.economy(worker, level, restored, 100);
        helper.assertTrue(!restored.contains("grade") && level.getBlockState(fill).is(Blocks.DIRT)
            && level.getBlockState(cut).isAir() && worker.getInventory().isEmpty(), "Unbalanced fill");
        helper.succeed();
    }

    private static void measure(GameTestHelper helper, List<Villager> workers, int count) {
        var level = helper.getLevel();
        var key = ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse("livingvillages:lumberjack"));
        while (workers.size() < count) {
            int i = workers.size();
            int x = 3 + 4 * (i % 10), z = 3 + 6 * (i / 10);
            var worker = helper.spawn(EntityTypes.VILLAGER, x, 1, z);
            worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), key));
            var data = Worker.state(worker, level);
            var bench = helper.absolutePos(new BlockPos(x + 1, 1, z));
            level.setBlockAndUpdate(bench, Blocks.CRAFTING_TABLE.defaultBlockState());
            data.putLong("bench", bench.asLong());
            workers.add(worker);
        }
        helper.runAfterDelay(220, () -> {
            var server = level.getServer();
            var runtime = Runtime.getRuntime();
            var times = server.getTickTimesNanos().clone();
            Arrays.sort(times);
            long active = workers.stream().filter(v -> v.isAlive() && Worker.matches(v)).count();
            helper.assertTrue(active == count, "Missing workers");
            LOG.info("LV_PROFILE workers={} mean_ms={} p95_ms={} heap_MiB={} plots={}", count,
                server.getAverageTickTimeNanos() / 1e6, times[94] / 1e6,
                (runtime.totalMemory() - runtime.freeMemory()) / 1048576,
                workers.stream().filter(v -> Worker.state(v, level).contains("plot")).count());
            if (count == 50) helper.succeed();
            else measure(helper, workers, count == 1 ? 10 : 50);
        });
    }

    private static void cycle(GameTestHelper helper, String scenario) {
        for (int x = 6; x < 45; x += 6) {
            for (int z = 6; z < 45; z += 6) {
                if (Math.abs(x - 24) < 10 && Math.abs(z - 24) < 10) continue;
                for (int y = 1; y <= 6; y++) helper.setBlock(x, y, z, Blocks.OAK_LOG);
                for (int a = -2; a <= 2; a++) {
                    for (int b = -2; b <= 2; b++) helper.setBlock(x + a, 7, z + b, Blocks.OAK_LEAVES);
                }
            }
        }
        helper.setBlock(24, 1, 24, Blocks.CRAFTING_TABLE);
        var center = helper.absolutePos(new BlockPos(24, 1, 24));
        LOG.info("LV_ARENA center={} surface={} top={}", center,
            TerrainSurface.above(helper.getLevel(), center.getX() - 1, center.getZ()),
            TerrainSurface.above(helper.getLevel(), center.getX() - 12, center.getZ()));
        var worker = helper.spawn(EntityTypes.VILLAGER, 23, 1, 24);
        if (scenario.length() == 6) {
            helper.runAfterDelay(1, () -> worker.getPersistentData().putInt("testTurn", Character.digit(scenario.charAt(5), 10)));
        }
        observe(helper, worker, 0);
    }

    private static void observe(GameTestHelper helper, Villager worker, int tick) {
        helper.runAfterDelay(500, () -> {
            var level = helper.getLevel();
            level.clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), 3200);
            var data = Worker.state(worker, level);
            LOG.info("LV_CYCLE tick={} pos={} task={} bag={} data={}", tick + 500, worker.blockPosition(),
                data.getStringOr("task", ""), worker.getInventory(), data);
            if (data.contains("plot")) {
                var store = HouseSites.stores(data).getFirst();
                if (level.getBlockEntity(store) instanceof net.minecraft.world.Container stock) {
                    LOG.info("LV_STOCK planks={} slabs={} logs={} path={}", stock.countItem(Blocks.OAK_PLANKS.asItem()),
                        stock.countItem(Blocks.OAK_SLAB.asItem()), stock.countItem(Blocks.OAK_LOG.asItem()), worker.getNavigation().getPath());
                }
            }
            if (data.contains("building") && !data.contains("roundTrip")) {
                data.putBoolean("roundTrip", true);
                var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                    net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
                worker.saveWithoutId(output);
                worker.load(net.minecraft.world.level.storage.TagValueInput.create(
                    net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
                helper.assertTrue(Worker.state(worker, level).getIntOr("building", -1) == data.getIntOr("building", 0), "Lost cursor");
            }
            if (data.getIntOr("tier", 0) == 1 && !data.contains("moving")) {
                var plot = BlockPos.of(data.getLongOr("plot", 0));
                var wall = plot.offset(Blueprint.current(data).parts().stream().filter(p -> p.state().is(Blocks.OAK_PLANKS)
                    && p.offset().getY() == 0).findFirst().orElseThrow().offset());
                var chest = new HouseSites(level, worker, data).inventory();
                if (!data.contains("damaged")) {
                    helper.assertTrue(level.getBlockState(wall).is(Blocks.OAK_PLANKS), "Missing original corner");
                    level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
                    data.putBoolean("damaged", true);
                } else if (level.getBlockState(wall).is(Blocks.OAK_PLANKS) && !data.contains("repaired")) {
                    var stock = new Stock(chest);
                    helper.assertTrue(stock.add(List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_AXE)))
                        && stock.commit(() -> true), "Cannot supply axe");
                    data.putBoolean("repaired", true);
                }
            }
            if (data.getIntOr("tier", 0) == 2 && !data.contains("moving")) {
                helper.assertTrue(data.getBooleanOr("repaired", false) && data.getBooleanOr("roundTrip", false)
                    && new HouseSites(level, worker, data).inventory().getContainerSize() == 54, "Skipped repair, storage or save");
                helper.succeed();
            } else if (tick >= 48500) helper.fail("Upgrade incomplete");
            else observe(helper, worker, tick + 500);
        });
    }
}
