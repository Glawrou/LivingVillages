package dev.livingvillages;

import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Задаёт правила профессии для выбора рецепта и распределения запасов. */
interface Production {
    /** Возвращает общий запас предмета, который работник оставляет при разгрузке указанного стака. */
    int keep(ItemStack stack);

    /** Возвращает одну единицу основного продукта профессии для проверки свободного места. */
    ItemStack product();

    /** Проверяет запасы в переданном хранилище и обновляет потребность в добыче. */
    boolean stocked(Container chest);

    /** Выбирает доступный рецепт по запасам и ведомости текущего дома или возвращает null. */
    Recipe choose(Container chest, Map<Item, Integer> currentBill);
}
