package dev.livingvillages.resident;

import dev.livingvillages.resident.action.ResidentGestures;
import java.util.function.Supplier;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/// Передаёт клиентам видимый предмет в руке без выдачи копии в инвентарь.
public final class WorkDisplay {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "livingvillages");
    private static final Supplier<AttachmentType<ItemStack>> HELD = TYPES.register("work_item",
        () -> AttachmentType.builder(() -> ItemStack.EMPTY).sync(ItemStack.OPTIONAL_STREAM_CODEC).build());

    private WorkDisplay() {}

    /// Регистрирует вложение с синхронизируемыми данными отображения.
    /// @param id Идентификатор записи.
    /// @param type Тип вложения, который требуется зарегистрировать.
    /// @return Зарегистрированный поставщик типа вложения.
    public static Supplier<AttachmentType<net.minecraft.nbt.CompoundTag>> registerView(String id,
            Supplier<AttachmentType<net.minecraft.nbt.CompoundTag>> type) {
        return TYPES.register(id, type);
    }

    /// Подключает типы синхронизируемых данных к шине.
    /// @param bus Шина событий NeoForge.
    public static void register(IEventBus bus) {
        Activity.init();
        ResidentGestures.init();
        TYPES.register(bus);
    }

    /// Возвращает предмет для отрисовки в правой руке.
    /// @param worker лесоруб
    /// @return визуальный предмет либо пустой стак, если руки свободны
    public static ItemStack visible(Villager worker) {
        var stack = worker.getExistingDataOrNull(HELD);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /// Временно показывает предмет в руке жителя для отображения работы.
    /// @param worker Житель, выполняющий действие.
    /// @param item Стопка предметов для отображения.
    public static void show(Villager worker, ItemStack item) {
        var data = worker.getPersistentData().getCompoundOrEmpty("livingvillages");
        if (data.getBooleanOr("replay", false)) return;
        if (!ItemStack.matches(visible(worker), item)) worker.setData(HELD, item.copy());
        data.putLong("hideItem", worker.level().getGameTime() + 2);
    }

    /// Убирает показанный предмет после окончания срока анимации.
    /// @param worker Житель, выполняющий действие.
    /// @param now Текущее время мира в игровых тактах.
    public static void expire(Villager worker, long now) {
        var data = worker.getPersistentData().getCompoundOrEmpty("livingvillages");
        if (data.contains("hideItem") && now >= data.getLongOr("hideItem", 0)) {
            if (!visible(worker).isEmpty()) worker.removeData(HELD);
            data.remove("hideItem");
        }
    }
}
