package dev.livingvillages.stock;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.forestry.Wood;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/// Выбирает, экипирует и проверяет инструменты работника.
public final class Equipment {
    private static final List<Item> AXES = List.of(Items.WOODEN_AXE, Items.GOLDEN_AXE, Items.STONE_AXE,
        Items.COPPER_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE);

    /// Порядок инструментов одной категории для отбора и проверки эпохи.
    public enum HandTool {
        /// Кирки.
        PICK(List.of(Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE,
            Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE)),
        /// Лопаты.
        SHOVEL(List.of(Items.WOODEN_SHOVEL, Items.GOLDEN_SHOVEL, Items.STONE_SHOVEL, Items.COPPER_SHOVEL,
            Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL)),
        /// Мотыги.
        HOE(List.of(Items.WOODEN_HOE, Items.GOLDEN_HOE, Items.STONE_HOE, Items.COPPER_HOE,
            Items.IRON_HOE, Items.DIAMOND_HOE, Items.NETHERITE_HOE));

        private final List<Item> items;

        HandTool(List<Item> items) { this.items = items; }

        /// Возвращает инструментальные предметы от простых к более совершенным.
        /// @return Предметы одной категории инструмента по порядку уровня.
        public List<Item> items() { return items; }

        /// Проверяет соответствие предмета виду инструмента.
        /// @param stack Проверяемая стопка предметов.
        /// @return true для подходящего инструмента.
        public boolean accepts(ItemStack stack) { return items.contains(stack.getItem()); }

        /// Находит уровень лучшего подходящего инструмента в инвентаре.
        /// @param inventory Проверяемый инвентарь.
        /// @return Индекс лучшего инструмента от нуля или −1 при отсутствии инструмента.
        public int rank(Container inventory) {
            for (int i = items.size() - 1; i >= 0; i--) {
                if (inventory.countItem(items.get(i)) > 0) return i;
            }
            return -1;
        }

        /// Выбирает лучший инструмент этой категории из инвентаря.
        /// @param inventory Проверяемый инвентарь.
        /// @return Стопка инструмента или пустая стопка.
        public ItemStack held(Container inventory) {
            int rank = rank(inventory);
            return rank < 0 ? ItemStack.EMPTY : new ItemStack(items.get(rank));
        }
    }

    /// Проверяет доступность ножниц для обработки листвы.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если хозяйство использует ножницы.
    public static boolean canShear(CompoundTag data) {
        return data.getIntOr("tier", 0) >= 3 && data.getBooleanOr("shears", false);
    }

    /// Выбирает топор по запомненному уровню инструмента.
    /// @param data Сохраняемое состояние жителя.
    /// @return Стопка топора работника.
    public static ItemStack axe(CompoundTag data) {
        int rank = data.getIntOr("axe", -1);
        return rank < 0 || rank >= AXES.size() ? ItemStack.EMPTY : new ItemStack(AXES.get(rank));
    }

    private static boolean usable(ItemStack stack) {
        return !stack.isEmpty() && !stack.isDamaged() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME);
    }

    static int upgrade(Container chest, CompoundTag data) {
        int score = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            var stack = chest.getItem(i);
            if (!usable(stack)) continue;
            int rank = AXES.indexOf(stack.getItem());
            if (rank > data.getIntOr("axe", -1)) score = Math.max(score, rank + 2);
            if (stack.is(Items.SHEARS) && !data.getBooleanOr("shears", false)) score = Math.max(score, 1);
        }
        return score;
    }

    /// Обновляет доступное оборудование после посещения сундука.
    /// @param chest Сундук или его инвентарь.
    /// @param data Сохраняемое состояние жителя.
    public static void visit(Container chest, CompoundTag data) {
        int best = data.getIntOr("axe", -1);
        int slot = -1;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!usable(stack)) continue;
            int rank = AXES.indexOf(stack.getItem());
            if (rank > best) {
                best = rank;
                slot = i;
            } else if (stack.is(Items.SHEARS) && !data.getBooleanOr("shears", false)) {
                data.putBoolean("shears", true);
                chest.removeItem(i, 1);
            }
        }
        if (slot >= 0) {
            data.putInt("axe", best);
            chest.removeItem(slot, 1);
        }
    }

    /// Определяет топор, необходимый для уровня дома.
    /// @param tier Уровень дома или оборудования.
    /// @return Предмет требуемого инструмента.
    public static Item required(int tier) {
        return AXES.get(requiredRank(tier));
    }

    /// Определяет минимальный уровень топора для улучшения дома.
    /// @param tier Уровень дома или оборудования.
    /// @return Требуемый уровень инструмента.
    public static int requiredRank(int tier) {
        if (tier < 1 || tier > Blueprint.LAST) throw new IllegalArgumentException("Invalid tier");
        if (tier <= 3) return 0;
        if (tier <= 6) return 2;
        if (tier <= 9) return 3;
        if (tier <= 12) return 4;
        return 5;
    }

    /// Определяет следующий доступный уровень дома по состоянию хозяйства.
    /// @param data Сохраняемое состояние жителя.
    /// @return Целевой уровень дома.
    public static int nextTier(CompoundTag data) {
        int next = data.getIntOr("tier", 0) + 1;
        if (next > Blueprint.LAST) return 0;
        return data.getIntOr("axe", -1) >= AXES.indexOf(required(next)) ? next : 0;
    }

    static List<Recipe> tools(Wood wood) {
        var plank = wood.block("planks");
        return List.of(new Recipe(Items.WOODEN_AXE, 1, plank, 3, 2),
            woodenPickaxe(wood),
            new Recipe(Items.WOODEN_HOE, 1, plank, 2, 2),
            new Recipe(Items.WOODEN_SHOVEL, 1, plank, 1, 2),
            new Recipe(Items.WOODEN_SWORD, 1, plank, 2, 1),
            new Recipe(Items.WOODEN_SPEAR, 1, plank, 1, 2));
    }

    /// Возвращает рецепт деревянной кирки из материалов выбранной породы.
    /// @param wood Семейство древесины.
    /// @return Рецепт кирки.
    public static Recipe woodenPickaxe(Wood wood) {
        return new Recipe(Items.WOODEN_PICKAXE, 1, wood.block("planks"), 3, 2);
    }
}
