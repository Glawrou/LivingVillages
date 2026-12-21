package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Needs {
    static void recover(Villager worker, CompoundTag data) {
        if (worker.tickCount % 1000 == 0) worker.heal(worker.getPose() == Pose.SLEEPING && !data.contains("nap") ? 5 : 1);
    }

    static void interruptMeal(Villager worker, ServerLevel level, CompoundTag data) {
        if (!data.contains("eating")) return;
        data.remove("eating");
        worker.stopUsingItem();
        var food = worker.getMainHandItem();
        if (!food.is(Items.APPLE) && !food.is(Items.BREAD)) return;
        worker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var left = worker.getInventory().addItem(food);
        if (!left.isEmpty()) worker.spawnAtLocation(level, left);
    }

    static int speed(CompoundTag data) {
        int energy = data.getIntOr("energy", 24000);
        int percent = energy > 18000 ? 100 : energy > 12000 ? 90 : energy > 6000 ? 75 : 50;
        return data.getIntOr("efficiency", 90) * percent / 100;
    }

    static boolean tick(Villager worker, ServerLevel level, CompoundTag data) {
        return tick(worker, level, data, Routine.bedtime(worker, level, data),
            Routine.profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.LEISURE);
    }

    static boolean tick(Villager worker, ServerLevel level, CompoundTag data, boolean sleeping, boolean canFetch) {
        long now = level.getGameTime();
        if (data.contains("eating")) {
            if (now < data.getLongOr("eating", 0)) return true;
            worker.stopUsingItem();
            if (worker.getMainHandItem().is(Items.APPLE) || worker.getMainHandItem().is(Items.BREAD)) {
                worker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                worker.heal(5);
                data.putInt("energy", Math.min(24000, data.getIntOr("energy", 0) + 8000));
                data.putInt("apples", data.getIntOr("apples", 0) + 1);
            }
            data.remove("eating");
        }
        if (data.contains("grade") || data.contains("building") || data.contains("moving")) return false;
        long day = Math.floorDiv(level.getOverworldClockTime() + 6000, 24000);
        if (day != data.getLongOr("day", -1)) {
            data.putLong("day", day);
            data.putInt("apples", 0);
        }
        int energy = Math.max(0, data.getIntOr("energy", 24000) - 1);
        data.putInt("energy", energy);
        if (sleeping || !data.contains("recovering") && energy > Integer.getInteger("livingvillages.hunger", 16000)
            || data.getIntOr("apples", 0) >= 3
            || worker.getPose() == Pose.SLEEPING || !worker.getMainHandItem().isEmpty()) return false;
        var bag = worker.getInventory();
        var food = bag.removeItemType(Items.APPLE, 1);
        if (food.isEmpty()) food = bag.removeItemType(Items.BREAD, 1);
        if (food.isEmpty() && data.contains("plot") && canFetch) {
            if (Trade.of(data) == Trade.WHEAT_FARMER) {
                var bread = new PersonalStorage(level, worker).find(HouseSites.stores(data), Items.BREAD);
                if (bread != null && Access.chest(worker, data, bread.position(), 1)) food = bread.takeOne();
                else if (bread != null && data.getLongOr("unreachable", Long.MIN_VALUE) != bread.position().asLong()) return true;
            }
        }
        if (food.isEmpty() && data.contains("plot") && canFetch) {
            if (data.getIntOr("tier", 0) > 0 && data.contains("village")) {
                var run = new SupplyRun(worker, level, data);
                if (run.collect(java.util.Map.of(Items.APPLE, 1, Items.BREAD, 1))) return true;
                food = run.askForApple();
            } else {
                var slot = new PersonalStorage(level, worker).find(HouseSites.stores(data), Items.APPLE);
                if (slot != null) {
                    if (!Access.chest(worker, data, slot.position(), 1)) return true;
                    food = slot.takeOne();
                }
            }
        }
        if (food.isEmpty()) return false;
        worker.getNavigation().stop();
        worker.setItemInHand(InteractionHand.MAIN_HAND, food);
        worker.startUsingItem(InteractionHand.MAIN_HAND);
        data.putLong("eating", now + 20);
        return true;
    }
}
