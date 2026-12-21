package dev.livingvillages;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.function.Supplier;

/** Передаёт клиентам видимый предмет в руке без выдачи копии в инвентарь. */
public final class WorkDisplay {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "livingvillages");
    private static final Supplier<AttachmentType<ItemStack>> HELD = TYPES.register("work_item",
        () -> AttachmentType.builder(() -> ItemStack.EMPTY).sync(ItemStack.OPTIONAL_STREAM_CODEC).build());

    private WorkDisplay() {}

    static Supplier<AttachmentType<net.minecraft.nbt.CompoundTag>> registerView(String id,
            Supplier<AttachmentType<net.minecraft.nbt.CompoundTag>> type) {
        return TYPES.register(id, type);
    }

    static void register(IEventBus bus) {
        Activity.init();
        ResidentGestures.init();
        TYPES.register(bus);
    }

    /** Возвращает предмет для отрисовки в правой руке.
     * @param worker лесоруб
     * @return визуальный предмет либо пустой стак, если руки свободны
     */
    public static ItemStack visible(Villager worker) {
        var stack = worker.getExistingDataOrNull(HELD);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    static void show(Villager worker, ItemStack item) {
        var data = worker.getPersistentData().getCompoundOrEmpty("livingvillages");
        if (data.getBooleanOr("replay", false)) return;
        if (!ItemStack.matches(visible(worker), item)) worker.setData(HELD, item.copy());
        data.putLong("hideItem", worker.level().getGameTime() + 2);
    }

    static void expire(Villager worker, long now) {
        var data = worker.getPersistentData().getCompoundOrEmpty("livingvillages");
        if (data.contains("hideItem") && now >= data.getLongOr("hideItem", 0)) {
            if (!visible(worker).isEmpty()) worker.removeData(HELD);
            data.remove("hideItem");
        }
    }
}
