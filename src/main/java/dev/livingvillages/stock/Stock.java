package dev.livingvillages.stock;

import dev.livingvillages.construction.Furnishings;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/// Работает с запасами и контейнерами жителя.
public final class Stock {
    private final Container source;
    private final SimpleContainer buffer;

    /// Проверяет, можно ли выгрузить предметы сверх резерва из сумки в склад.
    /// @param box Контейнер склада.
    /// @param bag Инвентарь, из которого забирают или в который передают припасы.
    /// @param keep Функция количества предметов, которое нужно оставить в сумке.
    /// @return true при наличии свободной ячейки или места для пополнения подходящей стопки.
    public static boolean canDeposit(Container box, Container bag, java.util.function.ToIntFunction<ItemStack> keep) {
        for (int i = 0; i < box.getContainerSize(); i++) {
            var stored = box.getItem(i);
            if (stored.isEmpty() || stored.getCount() < stored.getMaxStackSize()
                && bag.hasAnyMatching(s -> ItemStack.isSameItemSameComponents(stored, s)
                    && bag.countItem(s.getItem()) > keep.applyAsInt(s))) return true;
        }
        return false;
    }

    /// Создаёт редактируемый снимок инвентаря для предварительной проверки изменений.
    /// @param source Источник материалов.
    public Stock(Container source) {
        this.source = source;
        buffer = new SimpleContainer(source.getContainerSize());
        for (int i = 0; i < buffer.getContainerSize(); i++) buffer.setItem(i, source.getItem(i).copy());
    }

    /// Переносит содержимое между контейнерами целыми стопками.
    /// При нехватке места останавливается, оставляя остальные стопки в источнике.
    /// @param from Контейнер-источник.
    /// @param to Контейнер-получатель.
    /// @return true, если источник целиком разгружен.
    public static boolean transfer(Container from, Container to) {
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

    /// Готовит списание указанного количества предметов из снимка.
    /// @param item Предмет, участвующий в операции.
    /// @param count Количество предметов.
    /// @return true, если в снимке достаточно предметов.
    public boolean take(ItemLike item, int count) {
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

    /// Добавляет в снимок столько предметов, сколько помещается.
    /// @param stack Проверяемая стопка предметов.
    /// @return Число добавленных предметов.
    public int insert(ItemStack stack) {
        return stack.getCount() - buffer.addItem(stack.copy()).getCount();
    }

    boolean takeMatching(java.util.function.Predicate<ItemStack> matching, int count) {
        for (int i = 0; i < buffer.getContainerSize() && count > 0; i++) {
            if (matching.test(buffer.getItem(i))) count -= buffer.removeItem(i, count).getCount();
        }
        return count == 0;
    }

    /// Подготавливает извлечение одного предмета из ячейки снимка.
    /// @param slot Индекс ячейки контейнера.
    /// @return Стопка из одного предмета или пустая стопка.
    public ItemStack takeOne(int slot) {
        return buffer.removeItem(slot, 1);
    }

    /// Переносит из сумки предметы сверх заданного резерва и сохраняет изменения.
    /// @param bag Инвентарь, из которого забирают или в который передают припасы.
    /// @param reserve Функция резерва предметов в сумке.
    public void deposit(SimpleContainer bag, java.util.function.ToIntFunction<ItemStack> reserve) {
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

    /// Пытается разместить все переданные стопки в снимке.
    /// При нехватке места снимок может содержать часть предметов.
    /// @param items Стопки для размещения.
    /// @return true, если поместились все стопки.
    public boolean add(List<ItemStack> items) {
        return items.stream().allMatch(stack -> buffer.addItem(stack.copy()).isEmpty());
    }

    /// Выполняет связанное действие и применяет снимок только при его успехе.
    /// @param change Действие, возвращающее true в случае успеха.
    /// @return true, если действие прошло и изменения записаны в исходный контейнер.
    public boolean commit(BooleanSupplier change) {
        if (!change.getAsBoolean()) return false;
        commit();
        return true;
    }

    /// Записывает изменения из снимка в исходный контейнер и помечает его изменённым.
    public void commit() {
        for (int i = 0; i < buffer.getContainerSize(); i++) {
            if (!ItemStack.matches(source.getItem(i), buffer.getItem(i))) source.setItem(i, buffer.getItem(i));
        }
        source.setChanged();
    }
}
