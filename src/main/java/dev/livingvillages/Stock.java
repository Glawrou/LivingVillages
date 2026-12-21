package dev.livingvillages;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import java.util.List;
import java.util.function.BooleanSupplier;

final class Stock {
    private final Container source;
    private final SimpleContainer buffer;

    static boolean canDeposit(Container box, Container bag, java.util.function.ToIntFunction<ItemStack> keep) {
        for (int i = 0; i < box.getContainerSize(); i++) {
            var stored = box.getItem(i);
            if (stored.isEmpty() || stored.getCount() < stored.getMaxStackSize()
                && bag.hasAnyMatching(s -> ItemStack.isSameItemSameComponents(stored, s)
                    && bag.countItem(s.getItem()) > keep.applyAsInt(s))) return true;
        }
        return false;
    }

    Stock(Container source) {
        this.source = source;
        buffer = new SimpleContainer(source.getContainerSize());
        for (int i = 0; i < buffer.getContainerSize(); i++) buffer.setItem(i, source.getItem(i).copy());
    }

    // Переносит целые стаки по очереди. При нехватке места остаток остаётся в источнике.
    static boolean transfer(Container from, Container to) {
        for (int i = 0; i < from.getContainerSize(); i++) {
            var stack = from.getItem(i);
            if (stack.isEmpty()) continue;
            Stock stock = new Stock(to);
            if (!stock.add(List.of(stack))) return false;
            stock.commit();
            from.setItem(i, ItemStack.EMPTY);
        }
        return true;
    }

    boolean take(ItemLike item, int count) {
        if (Furnishings.family(item.asItem()) != null) {
            if (Furnishings.count(buffer, item.asItem()) < count) return false;
            for (int i = 0; count > 0 && i < buffer.getContainerSize(); i++) {
                if (Furnishings.accepts(item.asItem(), buffer.getItem(i))) count -= buffer.removeItem(i, count).getCount();
            }
            return count == 0;
        }
        return buffer.countItem(item.asItem()) >= count
            && buffer.removeItemType(item.asItem(), count).getCount() == count;
    }

    int insert(ItemStack stack) {
        return stack.getCount() - buffer.addItem(stack.copy()).getCount();
    }

    boolean takeMatching(java.util.function.Predicate<ItemStack> matching, int count) {
        for (int i = 0; i < buffer.getContainerSize() && count > 0; i++) {
            if (matching.test(buffer.getItem(i))) count -= buffer.removeItem(i, count).getCount();
        }
        return count == 0;
    }

    ItemStack takeOne(int slot) {
        return buffer.removeItem(slot, 1);
    }

    void deposit(SimpleContainer bag, java.util.function.ToIntFunction<ItemStack> reserve) {
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty()) continue;
            int amount = Math.min(stack.getCount(), bag.countItem(stack.getItem()) - reserve.applyAsInt(stack));
            if (amount <= 0) continue;
            int moved = insert(stack.copyWithCount(amount));
            if (moved > 0) bag.removeItem(i, moved);
        }
        commit();
    }

    boolean add(List<ItemStack> items) {
        return items.stream().allMatch(stack -> buffer.addItem(stack.copy()).isEmpty());
    }

    boolean commit(BooleanSupplier change) {
        if (!change.getAsBoolean()) return false;
        commit();
        return true;
    }

    void commit() {
        for (int i = 0; i < buffer.getContainerSize(); i++) {
            if (!ItemStack.matches(source.getItem(i), buffer.getItem(i))) source.setItem(i, buffer.getItem(i));
        }
        source.setChanged();
    }
}
