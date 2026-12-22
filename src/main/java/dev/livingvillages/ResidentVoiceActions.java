package dev.livingvillages;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

/** Исполняет разрешённые реакции разговора через общие действия жителей. */
final class ResidentVoiceActions {
    enum Intent { CHECK_FOOD, SHOW_FOOD, REQUEST_FOOD, AGREE, REFUSE, IGNORE }
    private static final int GIFT_INTERVAL_TICKS = 24_000;

    private ResidentVoiceActions() {}

    static boolean react(Villager resident, Intent intent) {
        return switch (intent) {
            case CHECK_FOOD -> food(resident).isEmpty() ? ResidentActions.disagree(resident) : ResidentActions.agree(resident);
            case SHOW_FOOD -> {
                var food = food(resident);
                yield !food.isEmpty() && ResidentActions.hold(resident, food.getItem())
                    || ResidentActions.disagree(resident);
            }
            case REQUEST_FOOD -> ResidentActions.disagree(resident);
            case AGREE -> ResidentActions.agree(resident);
            case REFUSE -> ResidentActions.disagree(resident);
            case IGNORE -> false;
        };
    }

    static boolean giveShownFood(Villager resident, ServerPlayer player, ItemStack shown) {
        if (!ResidentVoiceConfig.foodGifts() || shown.isEmpty() || resident.isUsingItem()) return false;
        var data = Worker.state(resident, player.level());
        long now = player.level().getGameTime();
        if (now < data.getLongOr("voiceGiftAfter", 0)) return false;
        var held = resident.getMainHandItem();
        var bag = resident.getInventory();
        boolean shownInHand = ItemStack.isSameItemSameComponents(held, shown);
        if (!shownInHand || !held.has(DataComponents.FOOD)) return false;
        int reserve = held.getCount();
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            var stack = bag.getItem(slot);
            if (ItemStack.isSameItemSameComponents(stack, shown)) reserve += stack.getCount();
        }
        var gift = held.copyWithCount(1);
        var inventory = player.getInventory();
        if (reserve < 2 || inventory.getSlotWithRemainingSpace(gift) < 0 && inventory.getFreeSlot() < 0) return false;
        if (!inventory.add(gift) || !gift.isEmpty()) return false;
        resident.setItemSlot(EquipmentSlot.MAINHAND, held.getCount() == 1 ? ItemStack.EMPTY : held.copyWithCount(held.getCount() - 1));
        data.putLong("voiceGiftAfter", now + GIFT_INTERVAL_TICKS);
        return true;
    }

    static ItemStack food(Villager resident) {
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
