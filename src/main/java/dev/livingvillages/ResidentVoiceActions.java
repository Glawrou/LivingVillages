package dev.livingvillages;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Исполняет разрешённые реакции разговора через общие действия жителей. */
final class ResidentVoiceActions {
    enum Intent { CHECK_FOOD, SHOW_FOOD, REQUEST_FOOD, BREAK_TARGET, FELL_TARGET, AGREE, REFUSE, IGNORE }
    private static final int GIFT_INTERVAL_TICKS = 24_000;

    private ResidentVoiceActions() {}

    static boolean react(Villager resident, Intent intent) {
        return switch (intent) {
            case CHECK_FOOD -> hasFood(resident) ? ResidentActions.agree(resident) : ResidentActions.disagree(resident);
            case SHOW_FOOD -> showFood(resident).isEmpty() ? ResidentActions.disagree(resident) : ResidentActions.agree(resident);
            case REQUEST_FOOD, BREAK_TARGET, FELL_TARGET -> ResidentActions.disagree(resident);
            case AGREE -> ResidentActions.agree(resident);
            case REFUSE -> ResidentActions.disagree(resident);
            case IGNORE -> false;
        };
    }

    static boolean hasFood(Villager resident) { return !food(resident).isEmpty(); }

    static String tryGazedWork(Villager resident, ServerPlayer player, ResidentGaze.Context context, Intent intent) {
        var target = context.target();
        if (target == null || target.block() == null) return "no_block_target";
        if (!player.mayBuild()) return "player_cannot_build";
        var level = player.level();
        var pos = target.pos();
        if (pos.distToCenterSqr(player.position()) > 144 || pos.distToCenterSqr(resident.position()) > 400
            || !level.isLoaded(pos)) return "target_outside_loaded_reach";
        if (!level.mayInteract(player, pos)) return "player_cannot_edit_target";
        if (level.getBlockState(pos) != target.block()) return "target_block_changed";
        if (!ResidentWork.breakable(level, pos, target.block())) return "target_block_unbreakable";
        if (intent == Intent.FELL_TARGET && !target.tree()) return "target_not_log";
        boolean started = intent == Intent.FELL_TARGET ? ResidentActions.fellTree(resident, Vec3.atCenterOf(pos))
            : ResidentActions.breakBlock(resident, pos, target.block());
        return started ? null : "resident_cannot_work_at_target";
    }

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
