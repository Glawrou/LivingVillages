package dev.livingvillages.gametest;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.resident.safety.Safety;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;

final class DailyTest {
    static void run(GameTestHelper helper) {
        var level = helper.getLevel();
        var worker = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, 18, 1, 18);
        worker.setNoAi(true);
        var job = ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse("livingvillages:lumberjack"));
        worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), job));
        var data = Worker.state(worker, level);
        var clock = level.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
        level.clockManager().setTotalTicks(clock, 18000);
        worker.tickCount = 1;
        worker.setOnGround(true);
        helper.assertTrue(!Routine.working(worker, level, data) && worker.getPose() == Pose.SLEEPING, "Ground sleep");
        worker.setHealth(8);
        worker.tickCount = 1000;
        Needs.tick(worker, level, data);
        helper.assertTrue(worker.getHealth() == 13, "Sleep recovery");
        worker.tickCount = 1001;
        var bed = worker.blockPosition().north();
        var state = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(Identifier.parse("white_bed"))
            .defaultBlockState().setValue(BedBlock.FACING, net.minecraft.core.Direction.NORTH);
        int flags = net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(bed.south(), state.setValue(BedBlock.PART, BedPart.FOOT), flags);
        level.setBlock(bed, state.setValue(BedBlock.PART, BedPart.HEAD), flags);
        worker.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed));
        helper.assertTrue(!Routine.working(worker, level, data) && worker.isSleeping(), "Bed sleep");
        level.clockManager().setTotalTicks(clock, 28000);
        helper.assertTrue(Routine.working(worker, level, data) && !worker.isSleeping()
            && !level.getBlockState(bed).getValue(BedBlock.OCCUPIED), "Wake up");
        worker.tickCount = 2000;
        Needs.tick(worker, level, data);
        helper.assertTrue(worker.getHealth() == 14, "Passive recovery");
        worker.tickCount++;
        level.setRainLevel(1);
        level.setThunderLevel(1);
        helper.assertTrue(Safety.react(worker, level, data), "Thunder ignored");
        level.setThunderLevel(0);
        helper.assertTrue(!Safety.react(worker, level, data), "Rain stopped work");
        level.setRainLevel(0);
        worker.setHealth(9);
        data.putInt("energy", 11000);
        worker.getInventory().addItem(new ItemStack(Items.APPLE, 2));
        helper.assertTrue(Needs.tick(worker, level, data) && worker.isUsingItem(), "Did not start eating");
        helper.runAfterDelay(21, () -> {
            Needs.tick(worker, level, data);
            helper.assertTrue(worker.getHealth() == 14 && data.getIntOr("apples", 0) == 1
                && worker.getInventory().countItem(Items.APPLE) == 1, "Meal did not finish");
            data.putInt("apples", 3);
            data.putInt("energy", 500);
            helper.assertTrue(!Needs.tick(worker, level, data) && worker.getInventory().countItem(Items.APPLE) == 1,
                "Fourth apple");
            succession(helper, worker);
            helper.succeed();
        });
    }

    private static void succession(GameTestHelper helper, net.minecraft.world.entity.npc.villager.Villager worker) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(25, 1, 25));
        var data = Worker.state(worker, level);
        var plots = Plots.of(level);
        helper.assertTrue(plots.reserve(worker.getUUID(), origin), "Estate");
        data.putLong("plot", origin.asLong());
        data.putInt("tier", 2);
        data.putInt("axe", 4);
        var home = new HouseSites(level, worker, data);
        data.putLong("bench", home.bench().asLong());
        level.setBlockAndUpdate(home.bench(), Blocks.CRAFTING_TABLE.defaultBlockState());
        for (var part : Blueprint.current(data).chests()) home.placeChest(origin.offset(part.offset()), part);
        home.inventory().setItem(31, new ItemStack(Items.DIAMOND_AXE));
        helper.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            worker.getBoundingBox().inflate(3)).isEmpty(), "Items already on the floor");
        worker.kill(level);
        var dropped = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            worker.getBoundingBox().inflate(3));
        helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(Items.IRON_AXE), "Death drops " + dropped.stream().map(e -> e.getItem().toString()).toList() + " state " + data);
        var heir = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, 17, 1, 17);
        var inherited = Worker.state(heir, level);
        inherited.putLong("bench", home.bench().asLong());
        plots.inherit(heir.getUUID(), inherited, level);
        var supplies = new HouseSites(level, heir, inherited).inventory();
        helper.assertTrue(plots.owns(heir.getUUID(), origin) && !plots.owns(worker.getUUID(), origin)
            && inherited.getIntOr("tier", 0) == 2 && !inherited.contains("axe")
            && supplies != null && supplies.getContainerSize() == 54, "Estate transfer");
        Equipment.visit(supplies, inherited);
        helper.assertTrue(Equipment.axe(inherited).is(Items.DIAMOND_AXE) && supplies.isEmpty(), "Successor equipment");
    }
}
