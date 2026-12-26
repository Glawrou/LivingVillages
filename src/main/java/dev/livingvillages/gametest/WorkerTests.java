package dev.livingvillages.gametest;

import dev.livingvillages.construction.BenchMove;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.Construction;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.forestry.Seedlings;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.CatchUp;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Schedule;
import dev.livingvillages.resident.safety.Safety;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/// Регистрирует и запускает основные серверные проверки лесоруба.
public final class WorkerTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
        DeferredRegister.create(Registries.TEST_FUNCTION, "livingvillages");

    /// Регистрирует основные серверные сценарии проверок лесоруба.
    /// @param bus Шина событий NeoForge.
    public static void install(IEventBus bus) {
        String scenario = System.getProperty("livingvillages.scenario", "suite");
        if (!net.neoforged.neoforge.server.loading.ServerModLoader.isGameTestServer()) return;
        if (!scenario.equals("suite")) {
            var run = TESTS.register(scenario, () -> (Consumer<GameTestHelper>)helper -> Scenarios.run(helper, scenario));
            TESTS.register(bus);
            bus.addListener((RegisterGameTestsEvent event) -> {
                if (scenario.equals("resume")) RestartTest.restore();
                var id = Identifier.parse("livingvillages:arena");
                var env = event.registerEnvironment(id);
                event.registerTest(run.key().identifier(), new FunctionGameTestInstance(run.key(),
                    new TestData<>(env, net.minecraft.world.level.Level.OVERWORLD, id, 50000, 0, true,
                        net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, true, 0)));
            });
            return;
        }
        var test = TESTS.register("profession", () -> WorkerTests::profession);
        var harvest = TESTS.register("harvest", () -> WorkerTests::harvest);
        var build = TESTS.register("build", () -> WorkerTests::build);
        var tree = TESTS.register("canopy", () -> WorkerTests::canopy);
        var survival = TESTS.register("survival", () -> WorkerTests::survival);
        var neighbors = TESTS.register("neighbors", () -> WorkerTests::neighbors);
        TESTS.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var id = Identifier.parse("livingvillages:yard");
            var env = event.registerEnvironment(id);
            event.registerTest(harvest.key().identifier(), new FunctionGameTestInstance(harvest.key(),
                new TestData<>(env, id, 100, 0, true)));
            event.registerTest(build.key().identifier(), new FunctionGameTestInstance(build.key(),
                new TestData<>(env, Identifier.parse("livingvillages:arena"), 100, 0, true)));
            event.registerTest(tree.key().identifier(), new FunctionGameTestInstance(tree.key(),
                new TestData<>(env, id, 100, 0, true)));
            event.registerTest(survival.key().identifier(), new FunctionGameTestInstance(survival.key(),
                new TestData<>(env, id, 100, 0, true)));
            event.registerTest(neighbors.key().identifier(), new FunctionGameTestInstance(neighbors.key(),
                new TestData<>(env, id, 900, 0, true)));
            event.registerTest(test.key().identifier(), new FunctionGameTestInstance(test.key(),
                new TestData<>(env, id, 520, 0, true)));
        });
    }

    private static void canopy(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 2));
        for (int x = 1; x <= 2; x++) {
            for (int z = 2; z <= 3; z++) {
                helper.setBlock(x, 0, z, Blocks.DIRT);
                for (int y = 1; y <= 3; y++) helper.setBlock(x, y, z, Blocks.DARK_OAK_LOG);
            }
        }
        helper.setBlock(3, 3, 2, Blocks.DARK_OAK_LOG);
        helper.setBlock(4, 0, 2, Blocks.DIRT);
        for (int y = 1; y <= 3; y++) helper.setBlock(4, y, 2, Blocks.DARK_OAK_LOG);
        var leaf = Blocks.DARK_OAK_LEAVES.defaultBlockState()
            .setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE, 1);
        helper.setBlock(3, 4, 2, leaf);
        helper.setBlock(4, 4, 2, leaf);
        helper.setBlock(2, 4, 2, leaf.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        var survey = new TreeSurvey(level, base, Territory.around(base));
        helper.assertTrue(!survey.step(level), "Survey exceeded per-tick budget");
        helper.assertTrue(survey.step(level), "Unexpected survey work");
        var owner = java.util.UUID.randomUUID();
        var data = new net.minecraft.nbt.CompoundTag();
        helper.assertTrue(survey.reserve(level, owner, data), "Survey rejected");
        long[] targets = data.getLongArray("tree").orElseThrow();
        helper.assertTrue(data.getIntOr("logs", 0) == 13 && data.getIntOr("roots", 0) == 4
            && targets.length == 14 && targets[13] == base.offset(2, 3, 0).asLong(), "Mixed canopies or lost branch");
        helper.assertTrue(!Plots.of(level).claim(java.util.UUID.randomUUID(), base.east(), level.getGameTime()), "Unreserved root");
        Plots.of(level).release(owner);
        helper.succeed();
    }

    private static void survival(GameTestHelper helper) {
        var level = helper.getLevel();
        var worker = helper.spawn(EntityTypes.VILLAGER, 3, 1, 3);
        var data = Worker.state(worker, level);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        worker.tickCount = 1;
        worker.setLastHurtByMob(player);
        Safety.react(worker, level, data);
        helper.assertTrue(!data.getBooleanOr("defend", true), "First strike");
        worker.tickCount = 2;
        worker.setLastHurtByMob(player);
        Safety.react(worker, level, data);
        helper.assertTrue(data.getBooleanOr("defend", false), "Second strike");
        worker.tickCount = 10;
        var zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 4, 1, 3);
        float before = zombie.getHealth();
        helper.assertTrue(Safety.react(worker, level, data) && zombie.getHealth() < before, "No defense");
        var creeper = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, 2, 1, 3);
        helper.assertTrue(Safety.react(worker, level, data) && data.getIntOr("threat", 0) == creeper.getId()
            && creeper.getHealth() == creeper.getMaxHealth(), "Creeper response");
        zombie.discard();
        creeper.discard();
        worker.tickCount = 20;
        helper.assertTrue(!Safety.react(worker, level, data), "Threat did not clear");
        helper.succeed();
    }

    private static void neighbors(GameTestHelper helper) {
        var level = helper.getLevel();
        var workers = new java.util.ArrayList<net.minecraft.world.entity.npc.villager.Villager>();
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                if (x == 0 || z == 0 || x == 6 || z == 6) helper.setBlock(x, 1, z, Blocks.OAK_FENCE);
            }
        }
        for (int x = 1; x <= 5; x += 2) {
            helper.setBlock(x, 1, 3, Blocks.CRAFTING_TABLE);
            workers.add(helper.spawn(EntityTypes.VILLAGER, x, 1, 2));
        }
        var registry = Plots.of(level);
        var base = helper.absolutePos(new net.minecraft.core.BlockPos(0, 0, 0)).offset(0, 0, 96);
        var first = workers.getFirst().getUUID();
        var second = workers.get(1).getUUID();
        helper.assertTrue(registry.reserve(first, base) && !registry.reserve(second, base.offset(4, 0, 0))
            && registry.reserve(second, base.offset(9, 0, 0)) && registry.protectedAt(base.offset(3, 0, -3))
            && !registry.protectedAt(base.offset(3, 0, -4)) && PlotLayout.align(-1) == -3 && PlotLayout.align(17) == 15, "Plot conflict");
        helper.assertTrue(registry.claim(first, base, 0) && !registry.claim(second, base, 1), "Shared tree");
        registry.release(first);
        helper.assertTrue(registry.claim(second, base, 2), "Tree still reserved");
        helper.runAfterDelay(820, () -> {
            var sites = new java.util.HashSet<Long>();
            for (var worker : workers) {
                helper.assertTrue(Worker.matches(worker), "Unassigned neighbor");
                var data = Worker.state(worker, level);
                helper.assertTrue(data.contains("bench") && sites.add(data.getLongOr("bench", 0)), "Shared bench");
            }
            helper.succeed();
        });
    }

    private static void carry(GameTestHelper helper, net.minecraft.world.entity.npc.villager.Villager worker,
                              net.minecraft.nbt.CompoundTag data) {
        var level = helper.getLevel();
        var source = net.minecraft.core.BlockPos.of(data.getLongOr("bench", 0));
        var target = net.minecraft.core.BlockPos.of(data.getLongOr("benchTarget", 0));
        helper.assertTrue(data.contains("benchTarget") && level.getBlockState(source).is(Blocks.CRAFTING_TABLE)
            && !level.getBlockState(target).is(Blocks.CRAFTING_TABLE), "Moved a remote table");
        for (var pos : java.util.List.of(source, target)) {
            var path = DryRoute.to(worker, level, Territory.around(PlotLayout.of(data).origin()), pos);
            helper.assertTrue(path != null, "No dry approach to " + pos);
            var feet = path.getTarget();
            worker.setPos(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
            for (int i = 0; i < (pos.equals(source) ? 20 : 10); i++) BenchMove.advance(worker, level, data);
            helper.assertTrue(data.contains("carryingBench") == pos.equals(source), "Wrong table cargo");
        }
    }

    private static void build(GameTestHelper helper) {
        var level = helper.getLevel();
        var worker = helper.spawn(EntityTypes.VILLAGER, 3, 1, 3);
        var data = Worker.state(worker, level);
        var center = helper.absolutePos(new net.minecraft.core.BlockPos(24, 3, 24));
        var origin = center.offset(-4, 0, -4);
        data.putLong("plot", origin.asLong());
        var lot = PlotLayout.of(data);
        var oldBench = origin.offset(4, 0, 4);
        for (int x = -1; x <= 9; x++) {
            for (int z = -1; z <= 11; z++)
                level.setBlockAndUpdate(origin.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
        }
        worker.setPos(oldBench.getX() + 1.5, oldBench.getY(), oldBench.getZ() + .5);
        level.setBlockAndUpdate(oldBench, Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(lot.bench().below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(lot.bench(), Blocks.SNOW.defaultBlockState());
        data.putLong("bench", oldBench.asLong());
        BenchMove.prepare(level, data, origin);
        carry(helper, worker, data);
        helper.assertTrue(level.getBlockState(lot.bench()).is(Blocks.CRAFTING_TABLE)
            && level.getBlockState(oldBench).isAir(), "Snow blocked bench");
        new HouseSites(level, worker, data).placeChest(lot.store(), null);
        var stock = (net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(lot.store());
        var materials = new net.minecraft.world.SimpleContainer(27);
        var plan = Blueprint.get(1, new Wood("oak"), 0);
        plan.bill().forEach((item, count) -> {
            for (int i = 0; i < count; i++) materials.addItem(new net.minecraft.world.item.ItemStack(item));
        });
        Stock.transfer(materials, stock);
        var extra = new net.minecraft.world.SimpleContainer(1);
        extra.addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_AXE));
        helper.assertTrue(!Stock.transfer(stock, extra), "Overwrote full chest");
        Equipment.visit(extra, data);
        helper.assertTrue(extra.isEmpty() && Equipment.axe(data).is(net.minecraft.world.item.Items.STONE_AXE), "Equip");
        data.putBoolean("replay", true);
        var house = new Construction(worker, level, data, stock);
        for (var part : plan.parts()) {
            var pos = origin.offset(part.offset());
            worker.setPos(pos.getX() + .5, pos.getY() + 2, pos.getZ() + .5);
            if (part.state().is(Blocks.OAK_DOOR) && !part.upper()) {
                var withdrawal = new Stock(stock);
                helper.assertTrue(withdrawal.take(Blocks.OAK_DOOR, 1) && withdrawal.commit(() -> true), "Door withdrawal");
                var door = new net.minecraft.world.item.ItemStack(Blocks.OAK_DOOR);
                int cursor = data.getIntOr("building", -1);
                helper.assertTrue(!house.advance(2000) && level.getBlockState(pos).isAir()
                    && data.getIntOr("building", -2) == cursor, "Built without a door");
                var returned = new Stock(stock);
                helper.assertTrue(returned.add(java.util.List.of(door)) && returned.commit(() -> true), "Door return");
            }
            helper.assertTrue(house.advance(2000), "Blocked at " + pos);
        }
        house.advance(2000);
        data.remove("replay");
        worker.setPos(lot.bench().getX() + .5, lot.bench().getY(), lot.bench().getZ() + 1.5);
        carry(helper, worker, data);
        data.putBoolean("replay", true);
        house.advance(2000);
        helper.assertTrue(data.getIntOr("tier", 0) == 1 && stock.isEmpty(), "House material balance");
        var sites = new HouseSites(level, worker, data);
        helper.assertTrue(level.getBlockState(sites.bench()).is(Blocks.CRAFTING_TABLE)
            && sites.inventory() != null && level.getBlockState(lot.store()).isAir(), "Workstations not moved");
        var wall = origin.offset(plan.parts().stream().filter(p -> p.state().is(Blocks.OAK_PLANKS)
            && p.offset().getY() == 0).findFirst().orElseThrow().offset());
        house = new Construction(worker, level, data, sites.inventory());
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        worker.setPos(wall.getX(), wall.getY(), wall.getZ());
        sites.inventory().setItem(0, new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS));
        for (int i = 0; i < plan.parts().size(); i++) house.advance(2000);
        helper.assertTrue(sites.inventory().isEmpty() && level.getBlockState(wall).is(Blocks.OAK_PLANKS), "Wall repair");
        var door = origin.offset(plan.entry());
        level.setBlockAndUpdate(door, Blocks.AIR.defaultBlockState());
        helper.assertTrue(level.getBlockState(door.above()).isAir(), "Upper door survived");
        sites.inventory().setItem(0, new net.minecraft.world.item.ItemStack(Blocks.OAK_DOOR));
        for (int i = 0; i <= plan.parts().size(); i++) house.advance(2000);
        helper.assertTrue(sites.inventory().isEmpty() && level.getBlockState(door).is(Blocks.OAK_DOOR)
            && level.getBlockState(door.above()).is(Blocks.OAK_DOOR), "Door repair");
        var box = sites.stores().getFirst();
        var original = level.getBlockState(box);
        level.setBlockAndUpdate(box, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(sites.bench(), Blocks.AIR.defaultBlockState());
        worker.getInventory().addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS, 12));
        var workshop = Worker.workshop(worker, level, data);
        workshop.advance(2000);
        workshop.advance(2000);
        helper.assertTrue(level.getBlockState(box) == original && sites.inventory() != null
            && level.getBlockState(sites.bench()).is(Blocks.CRAFTING_TABLE) && worker.getInventory().isEmpty()
            && Equipment.axe(data).is(net.minecraft.world.item.Items.STONE_AXE), "Workstation recovery");
        data.putInt("efficiency", 80);
        data.putInt("energy", 6000);
        helper.assertTrue(Needs.speed(data) == 40, "Hunger penalty");
        worker.setHealth(10);
        worker.getInventory().addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE));
        helper.assertTrue(Needs.tick(worker, level, data), "No meal");
        data.putLong("eating", 0);
        Needs.tick(worker, level, data);
        helper.assertTrue(worker.getHealth() >= 15 && data.getIntOr("apples", 0) == 1, "Meal recovery");
        var plots = Plots.of(level);
        helper.assertTrue(plots.reserve(worker.getUUID(), origin), "Plot unavailable");
        data.putLong("bench", center.asLong());
        plots.vacate(worker.getUUID(), data);
        var successor = new net.minecraft.nbt.CompoundTag();
        successor.putLong("bench", center.asLong());
        plots.inherit(java.util.UUID.randomUUID(), successor, level);
        helper.assertTrue(successor.getIntOr("tier", 0) == 1 && !successor.contains("axe"), "Estate inheritance");
        helper.succeed();
    }

    private static void harvest(GameTestHelper helper) {
        var level = helper.getLevel();
        var root = helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 3));
        var area = Territory.around(root);
        helper.assertTrue(area.contains(root) && !area.contains(root.offset(48, 0, 0)), "Boundary");
        helper.setBlock(3, 0, 3, Blocks.DIRT);
        helper.setBlock(3, 1, 3, Blocks.OAK_LOG);
        var worker = helper.spawn(EntityTypes.VILLAGER, 2, 1, 3);
        var data = Worker.state(worker, level);
        data.putLong("plot", root.asLong());
        data.putLongArray("tree", new long[]{root.asLong()});
        data.putLong("started", level.getGameTime());
        var forest = new Forestry(worker, level, data);
        WorkDisplay.show(worker, new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS));
        helper.assertTrue(WorkDisplay.visible(worker).is(Blocks.OAK_PLANKS.asItem()) && worker.getMainHandItem().isEmpty()
            && worker.getInventory().isEmpty(), "Display duplicated an item");
        WorkDisplay.expire(worker, level.getGameTime() + 2);
        helper.assertTrue(WorkDisplay.visible(worker).isEmpty(), "Display did not clear");
        for (int i = 0; i < 8; i++) worker.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(Blocks.STONE, 64));
        forest.advance(6000);
        helper.assertTrue(level.getBlockState(root).is(Blocks.OAK_LOG), "Lost log with full inventory");
        worker.getInventory().clearContent();
        helper.assertTrue(forest.advance(6000) && worker.getInventory().countItem(Blocks.OAK_LOG.asItem()) == 1, "Harvest");
        forest.advance(100);
        worker.getInventory().addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_SAPLING));
        data.putLong("plantPos", root.asLong());
        for (int i = 0; i < 10; i++) forest.advance(100);
        helper.assertTrue(level.getBlockState(root).is(Blocks.OAK_SAPLING), "Replant");
        var planks = Recipe.supplies(new Wood("oak")).getFirst();
        helper.assertTrue(planks.craft(worker.getInventory()) && !planks.craft(worker.getInventory())
            && worker.getInventory().countItem(Blocks.OAK_PLANKS.asItem()) == 4, "Recipe balance");
        var table = root.west(2);
        data.putLong("plot", table.offset(-1, 0, -10).asLong());
        level.setBlockAndUpdate(root, Blocks.AIR.defaultBlockState());
        worker.getInventory().addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS, 16));
        level.setBlockAndUpdate(root, Blocks.SNOW.defaultBlockState());
        var shop = Worker.workshop(worker, level, data);
        shop.advance(2000);
        shop.advance(2000);
        helper.assertTrue(level.getBlockState(root).is(Blocks.CHEST) && level.getBlockState(table).is(Blocks.CRAFTING_TABLE), "Workshop");
        level.setBlockAndUpdate(root, Blocks.AIR.defaultBlockState());
        shop.advance(2000);
        helper.assertTrue(level.getBlockState(root).is(Blocks.CHEST)
            && worker.getInventory().countItem(Blocks.OAK_PLANKS.asItem()) == 0, "Chest recovery");
        var source = root.east();
        level.setBlockAndUpdate(source, Blocks.OAK_LOG.defaultBlockState());
        data.putLongArray("tree", new long[]{source.asLong()});
        data.putInt("cut", 0);
        data.putInt("logs", 1);
        data.putString("trunk", "minecraft:oak_log");
        data.putLong("started", level.getGameTime());
        data.putLong("pending", 60);
        data.putInt("efficiency", 100);
        data.putInt("energy", 24000);
        data.remove("full");
        for (int i = 0; i < 3; i++) helper.assertTrue(CatchUp.run(worker, level, data), "Replay paused");
        helper.assertTrue(!CatchUp.run(worker, level, data) && level.getBlockState(source).isAir()
            && worker.getInventory().countItem(Blocks.OAK_LOG.asItem()) == 1
            && data.getIntOr("energy", 0) == 24000, "Replay duplicated a log or changed hunger");
        level.setBlockAndUpdate(source, Blocks.BIRCH_LOG.defaultBlockState());
        data.putInt("cut", 0);
        data.putLong("pending", 20);
        CatchUp.run(worker, level, data);
        helper.assertTrue(level.getBlockState(source).is(Blocks.BIRCH_LOG), "Changed tree was cut");
        helper.succeed();
    }

    private static void profession(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                if (x == 0 || z == 0 || x == 6 || z == 6) helper.setBlock(x, 1, z, Blocks.OAK_FENCE);
            }
        }
        helper.setBlock(3, 1, 3, Blocks.CRAFTING_TABLE);
        for (int tier = 1; tier <= Blueprint.LAST; tier++) {
            for (int turn = 0; turn < 4; turn++) {
                var plan = Blueprint.get(tier, new Wood("spruce"), turn);
                helper.assertTrue(plan.bill().get(Blocks.SPRUCE_DOOR.asItem()) == 1
                    && plan.bill().get(Blocks.SPRUCE_LOG.asItem()) > 0 && !plan.chests().isEmpty()
                    && plan.parts().stream().noneMatch(p -> p.state().is(Blocks.STONE) || p.state().is(Blocks.DIRT)
                    || p.state().is(Blocks.DIAMOND_ORE) || p.state().is(Blocks.DEEPSLATE_DIAMOND_ORE)), "Invalid bill");
            }
        }
        var gear = new net.minecraft.nbt.CompoundTag();
        var tools = new net.minecraft.world.SimpleContainer(2);
        tools.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_AXE));
        tools.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_AXE));
        Equipment.visit(tools, gear);
        helper.assertTrue(Equipment.axe(gear).is(net.minecraft.world.item.Items.DIAMOND_AXE)
            && tools.getItem(0).is(net.minecraft.world.item.Items.STONE_AXE) && tools.getItem(1).isEmpty(),
            "Only the best axe should leave storage");
        for (int tier = 1; tier <= Blueprint.LAST; tier++) {
            gear.putInt("tier", tier - 1);
            int rank = tier <= 3 ? 0 : tier <= 6 ? 2 : tier <= 9 ? 3 : tier <= 12 ? 4 : 5;
            gear.putInt("axe", rank - 1);
            helper.assertTrue(Equipment.nextTier(gear) == 0, "Early upgrade " + tier);
            gear.putInt("axe", rank);
            helper.assertTrue(Equipment.nextTier(gear) == tier, "Missing upgrade " + tier);
            gear.putInt("axe", 5);
            helper.assertTrue(Equipment.nextTier(gear) == tier && Equipment.axe(gear).is(net.minecraft.world.item.Items.DIAMOND_AXE),
                "Axe downgraded");
        }
        gear.putInt("tier", Blueprint.LAST);
        helper.assertTrue(Equipment.nextTier(gear) == 0, "Upgrade past the last level");
        var schedule = new Schedule(7, 6, 21, 80);
        var history = new net.minecraft.nbt.CompoundTag();
        history.putLong("plot", 1);
        CatchUp.snapshot(history, 100, 0, schedule, 3);
        CatchUp.snapshot(history, 48101, 48001, schedule, 3);
        var reload = history.copy();
        CatchUp.snapshot(reload, 48102, 48002, schedule, 3);
        var seeds = new net.minecraft.nbt.CompoundTag();
        var p = helper.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        Seedlings.plant(seeds, p);
        Seedlings.plant(seeds, p.east());
        Seedlings.accrue(seeds, 4096, 0);
        helper.assertTrue(!seeds.contains("growthQueue"), "Growth while random ticks disabled");
        Seedlings.accrue(seeds, 4096, 1);
        helper.assertTrue(seeds.getLongArray("growthQueue").orElseThrow().length == 2, "Lost a seedling");
        helper.setBlock(2, 1, 2, Blocks.STONE);
        Seedlings.step(helper.getLevel(), seeds, Territory.around(p));
        var saved = seeds.copy();
        Seedlings.step(helper.getLevel(), saved, Territory.around(p));
        helper.assertTrue(!saved.contains("growthQueue") && saved.getCompoundOrEmpty("seeds").isEmpty()
            && helper.getLevel().getBlockState(p).is(Blocks.STONE), "Stale seedling replay");
        helper.setBlock(2, 1, 2, Blocks.AIR);
        helper.assertTrue(reload.getLongOr("pending", 0) == 12000, "Duplicate catch-up");
        helper.assertTrue(schedule.at(999) == Schedule.Activity.SLEEP
            && schedule.at(1000) == Schedule.Activity.WORK
            && schedule.at(7000) == Schedule.Activity.LEISURE
            && schedule.at(15000) == Schedule.Activity.SLEEP, "Wrong clock boundaries");
        var a = helper.spawn(EntityTypes.VILLAGER, 2, 1, 3);
        var b = helper.spawn(EntityTypes.VILLAGER, 4, 1, 3);
        helper.runAfterDelay(350, () -> {
            helper.assertTrue(Worker.matches(a) ^ Worker.matches(b), "Expected one bench owner");
            var owner = Worker.matches(a) ? a : b;
            helper.setBlock(3, 1, 3, Blocks.AIR);
            helper.runAfterDelay(120, () -> {
                helper.assertTrue(Worker.matches(owner), "Lost job");
                helper.assertTrue(Worker.state(owner, helper.getLevel()).contains("bench"), "Missing workplace");
                helper.assertTrue(owner.getInventory().getContainerSize() == 8, "Unexpected inventory");
                var copy = EntityTypes.VILLAGER.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
                copy.restoreFrom(owner);
                helper.assertTrue(Worker.matches(copy) && copy.getUUID().equals(owner.getUUID()), "Lost identity");
                helper.assertTrue(copy.getPersistentData().equals(owner.getPersistentData()), "Lost task data");
                helper.assertTrue(copy.hasCustomName() && copy.getCustomName().equals(owner.getCustomName()), "Lost name");
                helper.succeed();
            });
        });
    }
}
