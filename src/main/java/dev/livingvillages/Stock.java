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
        return buffer.countItem(item.asItem()) >= count
            && buffer.removeItemType(item.asItem(), count).getCount() == count;
    }

    int insert(ItemStack stack) {
        return stack.getCount() - buffer.addItem(stack.copy()).getCount();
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
