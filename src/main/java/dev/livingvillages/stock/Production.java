package dev.livingvillages.stock;

import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/// Задаёт правила профессии для выбора рецепта и распределения запасов.
interface Production {
    /// Возвращает общий запас предмета, который работник оставляет при разгрузке указанного стака.
    /// @param stack Стопка проверяемого предмета.
    /// @return Общее число единиц предмета, оставляемых у работника.
    int keep(ItemStack stack);

    /// Возвращает одну единицу основного продукта профессии для проверки свободного места.
    /// @return Стопка из одной единицы основного продукта.
    ItemStack product();

    /// Проверяет запасы в переданном хранилище и обновляет потребность в добыче.
    /// @param chest Инвентарь рабочего склада.
    /// @return true, если запас продукции достаточен.
    boolean stocked(Container chest);

    /// Выбирает доступный рецепт по запасам и ведомости текущего дома или возвращает null.
    /// @param chest Инвентарь рабочего склада.
    /// @param currentBill Смета действующего дома.
    /// @return Подходящий рецепт или null.
    Recipe choose(Container chest, Map<Item, Integer> currentBill);
}
