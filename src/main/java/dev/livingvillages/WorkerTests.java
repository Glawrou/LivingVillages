package dev.livingvillages;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Consumer;

final class WorkerTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
        DeferredRegister.create(Registries.TEST_FUNCTION, "livingvillages");

    static void install(IEventBus bus) {
        var test = TESTS.register("profession", () -> WorkerTests::profession);
        var harvest = TESTS.register("harvest", () -> WorkerTests::harvest);
        TESTS.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var id = Identifier.parse("livingvillages:yard");
            var env = event.registerEnvironment(id);
            event.registerTest(harvest.key().identifier(), new FunctionGameTestInstance(harvest.key(),
                new TestData<>(env, id, 100, 0, true)));
            event.registerTest(test.key().identifier(), new FunctionGameTestInstance(test.key(),
                new TestData<>(env, id, 520, 0, true)));
        });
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
        for (int i = 0; i < 8; i++) worker.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(Blocks.STONE, 64));
        forest.advance(6000);
        helper.assertTrue(level.getBlockState(root).is(Blocks.OAK_LOG), "Lost log with full inventory");
        worker.getInventory().clearContent();
        helper.assertTrue(forest.advance(6000) && worker.getInventory().countItem(Blocks.OAK_LOG.asItem()) == 1, "Harvest");
        forest.advance(100);
        worker.getInventory().addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_SAPLING));
        data.putLong("plantPos", root.asLong());
        forest.advance(100);
        helper.assertTrue(level.getBlockState(root).is(Blocks.OAK_SAPLING), "Replant");
        var planks = Recipe.supplies(new Wood("oak")).getFirst();
        helper.assertTrue(planks.craft(worker.getInventory()) && !planks.craft(worker.getInventory())
            && worker.getInventory().countItem(Blocks.OAK_PLANKS.asItem()) == 4, "Recipe balance");
        var table = root.west(2);
        data.putLong("plot", table.offset(-1, 0, -10).asLong());
        level.setBlockAndUpdate(root, Blocks.AIR.defaultBlockState());
        worker.getInventory().addItem(new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS, 16));
        var shop = new Workshop(worker, level, data);
        shop.advance(2000);
        shop.advance(2000);
        helper.assertTrue(level.getBlockState(root).is(Blocks.CHEST) && level.getBlockState(table).is(Blocks.CRAFTING_TABLE), "Workshop");
        level.setBlockAndUpdate(root, Blocks.AIR.defaultBlockState());
        shop.advance(2000);
        helper.assertTrue(level.getBlockState(root).is(Blocks.CHEST)
            && worker.getInventory().countItem(Blocks.OAK_PLANKS.asItem()) == 0, "Chest recovery");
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
        var schedule = new Schedule(7, 6, 21, 80);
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
