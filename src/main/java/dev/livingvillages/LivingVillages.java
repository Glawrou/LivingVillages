package dev.livingvillages;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.Set;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Регистрирует профессию и рабочее место с единственным владельцем. */
@Mod("livingvillages")
public final class LivingVillages {
    private static final DeferredRegister<PoiType> SITES =
        DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "livingvillages");
    private static final DeferredRegister<VillagerProfession> JOBS =
        DeferredRegister.create(Registries.VILLAGER_PROFESSION, "livingvillages");
    private static final DeferredHolder<PoiType, PoiType> SITE = SITES.register("workbench",
        () -> new PoiType(Set.of(Blocks.CRAFTING_TABLE.defaultBlockState()), 1, 1));
    private static final DeferredHolder<VillagerProfession, VillagerProfession> JOB = JOBS.register("lumberjack", () -> new VillagerProfession(
        Component.translatable("profession.livingvillages.lumberjack"),
        site -> site.is(SITE.key()), site -> site.is(SITE.key()),
        ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMap.ofEntries()));

    /** Подключает реестры к шине событий мода.
     * @param bus шина NeoForge для этого мода
     */
    public LivingVillages(IEventBus bus) {
        WorkDisplay.register(bus);
        SITES.register(bus);
        JOBS.register(bus);
        if (Boolean.getBoolean("livingvillages.tests")) WorkerTests.install(bus);
    }

    static boolean isWorker(Villager villager) {
        return villager.getVillagerData().profession().is(JOB.key());
    }
}
