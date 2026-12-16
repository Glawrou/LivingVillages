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
        TESTS.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var id = Identifier.parse("livingvillages:yard");
            var env = event.registerEnvironment(id);
            event.registerTest(test.key().identifier(), new FunctionGameTestInstance(test.key(),
                new TestData<>(env, id, 520, 0, true)));
        });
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
