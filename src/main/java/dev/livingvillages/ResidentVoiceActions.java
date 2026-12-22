package dev.livingvillages;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

/** Исполняет разрешённые реакции разговора через общие действия жителей. */
final class ResidentVoiceActions {
    enum Intent { CHECK_FOOD, SHOW_FOOD, AGREE, REFUSE, IGNORE }

    private ResidentVoiceActions() {}

    static boolean react(Villager resident, Intent intent) {
        return switch (intent) {
            case CHECK_FOOD -> food(resident).isEmpty() ? ResidentActions.disagree(resident) : ResidentActions.agree(resident);
            case SHOW_FOOD -> {
                var food = food(resident);
                yield !food.isEmpty() && ResidentActions.hold(resident, food.getItem())
                    || ResidentActions.disagree(resident);
            }
            case AGREE -> ResidentActions.agree(resident);
            case REFUSE -> ResidentActions.disagree(resident);
            case IGNORE -> false;
        };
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
