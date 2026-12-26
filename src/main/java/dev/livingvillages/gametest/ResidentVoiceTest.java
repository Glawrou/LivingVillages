package dev.livingvillages.gametest;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.action.ResidentOrders;
import dev.livingvillages.resident.voice.ResidentGaze;
import dev.livingvillages.resident.voice.ResidentVoiceCommand;
import dev.livingvillages.resident.voice.ResidentVoiceOrders;
import dev.livingvillages.resident.voice.ResidentVoiceTarget;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.trade.Trade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/// Проверяет голосовой разбор и фактическое исполнение поручений на сервере.
final class ResidentVoiceTest {
    static void run(GameTestHelper helper) {
        var level = helper.getLevel();
        var worker = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, 12, 1, 12);
        LivingVillages.appoint(worker, Trade.MINER);
        var player = helper.makeMockServerPlayerInLevel();
        var start = worker.position();
        player.setPos(start.add(0, 0, 3));
        helper.assertTrue(ResidentVoiceTarget.available(player, worker), "Could not listen at three blocks");
        player.setPos(start.add(0, 0, 3.25));
        helper.assertFalse(ResidentVoiceTarget.available(player, worker), "Listened beyond three blocks");
        player.setPos(start.add(0, 0, 2));
        worker.setPose(Pose.SLEEPING);
        var data = Worker.state(worker, level);
        helper.assertFalse(ResidentVoiceTarget.available(player, worker), "Listened while lying down");
        Worker.greet(worker, level, player);
        helper.assertFalse(data.contains("visitor"), "Greeted while sleeping");
        worker.hurtServer(level, level.damageSources().playerAttack(player), 1);
        helper.assertFalse(ResidentVoiceTarget.asleep(worker), "Player hit did not wake worker");

        var focus = new ResidentGaze.Context(0, null, 0);
        worker.getInventory().addItem(new ItemStack(Items.APPLE));
        var show = ResidentVoiceOrders.execute(ResidentVoiceCommand.parse("Покажи мне яблоко"), worker, player, focus);
        helper.assertTrue(show.refusal() == null && worker.getMainHandItem().is(Items.APPLE), "Did not show requested apple");
        var follow = ResidentVoiceOrders.execute(ResidentVoiceCommand.parse("Иди за мной"), worker, player, focus);
        helper.assertTrue(follow.endConversation() && ResidentOrders.active(worker), "Follow order did not start");
        var cancel = ResidentVoiceOrders.execute(ResidentVoiceCommand.parse("Вернись к работе"), worker, player, focus);
        helper.assertTrue(cancel.endConversation() && !ResidentOrders.active(worker), "Return to work did not cancel follow");

        var assumedYard = helper.absolutePos(new BlockPos(24, 1, 24));
        data.putLong("plot", assumedYard.asLong());
        var foreignChest = HouseSites.stores(data).getFirst();
        level.setBlockAndUpdate(foreignChest, Blocks.CHEST.defaultBlockState());
        new PersonalStorage(level, player.getUUID()).mark(foreignChest);
        Activity.publish(worker, data);
        helper.assertTrue(Activity.view(worker).getLongArray("stores").orElseThrow().length == 0, "Displayed someone else's chest");

        var dirt = new BlockPos(13, 1, 12);
        helper.setBlock(dirt, Blocks.DIRT);
        var target = new ResidentGaze.Target(helper.absolutePos(dirt), Blocks.DIRT.defaultBlockState(), null,
            "block", "minecraft:dirt", Direction.UP);
        var order = ResidentVoiceOrders.execute(ResidentVoiceCommand.parse("Сломай этот блок"), worker, player,
            new ResidentGaze.Context(0, target, 1300));
        helper.assertTrue(order.refusal() == null && order.endConversation(), "Break order did not start: " + order.refusal());
        helper.succeedWhen(() -> {
            ResidentOrders.tick(worker, level, data);
            helper.assertBlockNotPresent(Blocks.DIRT, dirt);
        });
    }
}
