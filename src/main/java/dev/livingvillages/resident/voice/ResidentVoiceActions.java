package dev.livingvillages.resident.voice;

import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.action.ResidentActions;
import dev.livingvillages.stock.Stock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

/// Исполняет разрешённые реакции разговора через общие действия жителей.
final class ResidentVoiceActions {
    enum Intent {
        /// Проверка наличия еды.
        CHECK_FOOD,
        /// Просьба показать еду.
        SHOW_FOOD,
        /// Просьба дать еду.
        REQUEST_FOOD,
        /// Команда жителю.
        COMMAND,
        /// Согласие.
        AGREE,
        /// Отказ.
        REFUSE,
        /// Реплика без действия.
        IGNORE
    }
    private static final int GIFT_INTERVAL_TICKS = 24_000;

    private ResidentVoiceActions() {}

    static boolean react(Villager resident, Intent intent) {
        return switch (intent) {
            case CHECK_FOOD -> hasFood(resident) ? ResidentActions.agree(resident) : ResidentActions.disagree(resident);
            case SHOW_FOOD -> showFood(resident).isEmpty() ? ResidentActions.disagree(resident) : ResidentActions.agree(resident);
            case REQUEST_FOOD, COMMAND -> ResidentActions.disagree(resident);
            case AGREE -> ResidentActions.agree(resident);
            case REFUSE -> ResidentActions.disagree(resident);
            case IGNORE -> false;
        };
    }

    static boolean hasFood(Villager resident) { return !food(resident).isEmpty(); }

    static ItemStack showFood(Villager resident) {
        if (resident.isUsingItem()) return ItemStack.EMPTY;
        var food = food(resident);
        if (food.isEmpty() || !ResidentActions.hold(resident, food.getItem())) return ItemStack.EMPTY;
        var displayed = resident.getMainHandItem();
        return displayed.has(DataComponents.FOOD) ? displayed.copyWithCount(1) : ItemStack.EMPTY;
    }

    static String tryGiveShownFood(Villager resident, ServerPlayer player, ItemStack shown) {
        if (!ResidentVoiceConfig.foodGifts()) return "food_gifts_disabled";
        if (shown.isEmpty()) return "no_shown_food";
        if (resident.isUsingItem()) return "resident_using_item";
        var data = Worker.state(resident, player.level());
        long now = player.level().getGameTime();
        if (now < data.getLongOr("voiceGiftAfter", 0)) return "gift_cooldown";
        var held = resident.getMainHandItem();
        var bag = resident.getInventory();
        boolean shownInHand = ItemStack.isSameItemSameComponents(held, shown);
        int reserve = shownInHand ? held.getCount() : 0;
        int bagSlot = -1;
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            var stack = bag.getItem(slot);
            if (ItemStack.isSameItemSameComponents(stack, shown)) {
                reserve += stack.getCount();
                if (bagSlot < 0) bagSlot = slot;
            }
        }
        var inventory = player.getInventory();
        if (reserve < 2) return "no_spare_food";
        if (inventory.getSlotWithRemainingSpace(shown) < 0 && inventory.getFreeSlot() < 0) return "player_inventory_full";

        if (shownInHand) {
            var gift = held.copyWithCount(1);
            if (!inventory.add(gift) || !gift.isEmpty()) return "gift_transfer_failed";
            var remainder = held.getCount() == 1 ? ItemStack.EMPTY : held.copyWithCount(held.getCount() - 1);
            resident.setItemSlot(EquipmentSlot.MAINHAND, remainder);
        } else {
            var stock = new Stock(bag);
            var gift = stock.takeOne(bagSlot);
            if (!stock.commit(() -> inventory.add(gift) && gift.isEmpty())) return "gift_transfer_failed";
        }
        data.putLong("voiceGiftAfter", now + GIFT_INTERVAL_TICKS);
        return null;
    }

    private static ItemStack food(Villager resident) {
        var held = resident.getMainHandItem();
        if (held.has(DataComponents.FOOD)) return held;
        var bag = resident.getInventory();
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            var stack = bag.getItem(slot);
            if (stack.has(DataComponents.FOOD)) return stack;
        }
        return ItemStack.EMPTY;
    }
}
