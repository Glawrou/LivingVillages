package dev.livingvillages;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.phys.Vec2;

/** Даёт клиентским экранам и рендерам доступ к отображаемым данным жителей. */
public final class ResidentPresentation {
    private ResidentPresentation() {}

    /** Возвращает только синхронизируемые сведения о жителе для чтения клиентом. */
    public static CompoundTag view(Villager resident) { return Activity.view(resident); }

    /** Возвращает ключ занятия из переданного снимка жителя. */
    public static String activity(CompoundTag view) { return Activity.action(view); }

    /** Строит локализованное имя по сохранённым индексам имени и фамилии. */
    public static Component name(int first, int last) { return Routine.name(first, last); }

    /** Возвращает предмет рабочего блока для окна переданного дома. */
    public static Item station(CompoundTag house) {
        var trade = Trade.of(house);
        return (trade == null ? LivingVillages.WORKSTATIONS.chopping.get() : trade.station()).asItem();
    }

    /** Возвращает узор знамени из снимка деревни и реестра узоров. */
    public static BannerPatternLayers banner(HolderLookup.Provider registries, CompoundTag flag) {
        return VillageStyle.bannerPatterns(registries, flag);
    }

    /** Возвращает повороты головы по вертикали и горизонтали в градусах для текущей доли тика. */
    public static Vec2 gesture(Villager resident, float partialTick) {
        var angles = ResidentGestures.angles(resident, partialTick);
        return new Vec2(angles.pitch(), angles.yaw());
    }

    /** Возвращает ориентацию спящего жителя из его видимого состояния. */
    public static Direction sleepFacing(Villager resident, CompoundTag view) { return Resting.facing(resident, view); }

    /** Возвращает ванильную основу внешнего вида профессии или null для лесоруба. */
    public static ResourceKey<VillagerProfession> modelProfession(Villager resident) {
        if (LivingVillages.archer(resident)) return VillagerProfession.FLETCHER;
        var trade = LivingVillages.trade(resident);
        if (trade == null) return null;
        return trade == Trade.MINER ? VillagerProfession.MASON : VillagerProfession.FARMER;
    }
}
