package dev.livingvillages.resident.routine;

import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyRun;
import dev.livingvillages.trade.Trade;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/// Управляет расходом сил, голодом и едой жителя.
public final class Needs {
    /// Периодически восстанавливает здоровье с учётом состояния сна.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    public static void recover(Villager worker, CompoundTag data) {
        if (worker.tickCount % 1000 == 0) worker.heal(worker.getPose() == Pose.SLEEPING && !data.contains("nap") ? 5 : 1);
    }

    /// Прерывает текущий приём пищи и сбрасывает его состояние.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public static void interruptMeal(Villager worker, ServerLevel level, CompoundTag data) {
        if (!data.contains("eating")) return;
        data.remove("eating");
        worker.stopUsingItem();
        var food = worker.getMainHandItem();
        if (!meal(food)) return;
        worker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var left = worker.getInventory().addItem(food);
        if (!left.isEmpty()) worker.spawnAtLocation(level, left);
    }

    /// Вычисляет скорость работы с учётом запасов сил и личного распорядка.
    /// @param data Сохраняемое состояние жителя.
    /// @return Прогресс работы за такт в сотых долях такта.
    public static int speed(CompoundTag data) {
        int energy = data.getIntOr("energy", 24000);
        int percent = energy > 18000 ? 100 : energy > 12000 ? 90 : energy > 6000 ? 75 : 50;
        return data.getIntOr("efficiency", 90) * percent / 100;
    }

    /// Обновляет голод, употребление пищи и поиск еды текущего жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если приём пищи или его подготовка занимают текущий такт.
    public static boolean tick(Villager worker, ServerLevel level, CompoundTag data) {
        return tick(worker, level, data, Routine.bedtime(worker, level, data),
            Routine.profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.LEISURE);
    }

    /// Обновляет голод, употребление пищи и поиск еды текущего жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param sleeping true, если наступило время сна.
    /// @param canFetch true, если допустимо пойти за едой.
    /// @return true, если приём пищи или его подготовка занимают текущий такт.
    public static boolean tick(Villager worker, ServerLevel level, CompoundTag data, boolean sleeping, boolean canFetch) {
        long now = level.getGameTime();
        if (data.contains("eating")) {
            if (now < data.getLongOr("eating", 0)) return true;
            worker.stopUsingItem();
            var held = worker.getMainHandItem();
            if (meal(held)) {
                worker.setItemInHand(InteractionHand.MAIN_HAND,
                    held.getCount() > 1 ? held.copyWithCount(held.getCount() - 1) : ItemStack.EMPTY);
                worker.heal(5);
                data.putInt("energy", Math.min(24000, data.getIntOr("energy", 0) + 8000));
                data.putInt("apples", data.getIntOr("apples", 0) + 1);
                if (ResidentDiagnostics.enabled(level)) {
                    ResidentDiagnostics.meal(worker, level, BuiltInRegistries.ITEM.getKey(held.getItem()).toString(),
                        data.getIntOr("energy", 0));
                }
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
            || worker.getPose() == Pose.SLEEPING || worker.isUsingItem()) return false;
        var held = worker.getMainHandItem();
        var food = meal(held) ? held : takeMeal(worker, held);
        if (food.isEmpty() && !held.isEmpty()) return false;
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

    private static boolean meal(ItemStack stack) { return stack.is(Items.APPLE) || stack.is(Items.BREAD); }

    private static ItemStack takeMeal(Villager worker, ItemStack held) {
        var bag = worker.getInventory();
        if (held.isEmpty()) {
            var apple = bag.removeItemType(Items.APPLE, 1);
            return apple.isEmpty() ? bag.removeItemType(Items.BREAD, 1) : apple;
        }
        if (!bag.hasAnyMatching(Needs::meal)) return ItemStack.EMPTY;
        var stock = new Stock(bag);
        int slot = -1;
        for (int index = 0; index < bag.getContainerSize(); index++) {
            if (bag.getItem(index).is(Items.APPLE)) {
                slot = index;
                break;
            }
            if (slot < 0 && bag.getItem(index).is(Items.BREAD)) slot = index;
        }
        var food = stock.takeOne(slot);
        if (!stock.add(java.util.List.of(held))) return ItemStack.EMPTY;
        stock.commit();
        return food;
    }
}
