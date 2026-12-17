package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Needs {
    static int speed(CompoundTag data) {
        int energy = data.getIntOr("energy", 24000);
        int percent = energy > 18000 ? 100 : energy > 12000 ? 90 : energy > 6000 ? 75 : 50;
        return data.getIntOr("efficiency", 90) * percent / 100;
    }

    static boolean tick(Villager worker, ServerLevel level, CompoundTag data) {
        long now = level.getGameTime();
        if (data.contains("eating")) {
            if (now < data.getLongOr("eating", 0)) return true;
            worker.stopUsingItem();
            if (worker.getMainHandItem().is(Items.APPLE)) {
                worker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                worker.heal(5);
                data.putInt("energy", Math.min(24000, data.getIntOr("energy", 0) + 8000));
                data.putInt("apples", data.getIntOr("apples", 0) + 1);
            }
            data.remove("eating");
        }
        if (worker.tickCount % 1000 == 0) worker.heal(worker.getPose() == Pose.SLEEPING && !data.contains("nap") ? 5 : 1);
        if (data.contains("grade") || data.contains("building") || data.contains("moving")) return false;
        long day = Math.floorDiv(level.getOverworldClockTime() + 6000, 24000);
        if (day != data.getLongOr("day", -1)) {
            data.putLong("day", day);
            data.putInt("apples", 0);
        }
        int energy = Math.max(0, data.getIntOr("energy", 24000) - 1);
        data.putInt("energy", energy);
        if (Routine.bedtime(worker, level, data) || energy > Integer.getInteger("livingvillages.hunger", 16000) || data.getIntOr("apples", 0) >= 3
            || worker.getPose() == Pose.SLEEPING || !worker.getMainHandItem().isEmpty()) return false;
        var bag = worker.getInventory();
        var apple = bag.removeItemType(Items.APPLE, 1);
        if (apple.isEmpty() && data.contains("plot") && Routine.profile(worker, data).at(level.getOverworldClockTime())
            == Schedule.Activity.LEISURE) {
            var slot = new PersonalStorage(level, worker).find(HouseSites.stores(data), Items.APPLE);
            if (slot != null) {
                if (!Access.reach(worker, data, slot.position())) return true;
                apple = slot.takeOne();
            }
        }
        if (apple.isEmpty()) return false;
        worker.getNavigation().stop();
        worker.setItemInHand(InteractionHand.MAIN_HAND, apple);
        worker.startUsingItem(InteractionHand.MAIN_HAND);
        data.putLong("eating", now + 20);
        return true;
    }
}
