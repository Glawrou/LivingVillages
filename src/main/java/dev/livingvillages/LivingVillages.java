package dev.livingvillages;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.Set;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Регистрирует профессию и рабочее место с единственным владельцем. */
@Mod("livingvillages")
public final class LivingVillages {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("livingvillages");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("livingvillages");
    private static final net.neoforged.neoforge.registries.DeferredBlock<GuardPost> POST = BLOCKS.registerBlock("guard_post", GuardPost::new,
        () -> net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));
    private static final net.neoforged.neoforge.registries.DeferredBlock<ComposterBlock> FIELD_COMPOSTER =
        BLOCKS.registerBlock("field_composter", ComposterBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.COMPOSTER));

    static {
        ITEMS.registerSimpleBlockItem(POST);
        ITEMS.registerSimpleBlockItem(FIELD_COMPOSTER);
    }
    private static final DeferredRegister<PoiType> SITES =
        DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "livingvillages");
    private static final DeferredRegister<VillagerProfession> JOBS =
        DeferredRegister.create(Registries.VILLAGER_PROFESSION, "livingvillages");
    private static final DeferredHolder<VillagerProfession, VillagerProfession> JOB =
        registerJob("lumberjack", "workbench", () -> Blocks.CRAFTING_TABLE);

    private static final DeferredHolder<VillagerProfession, VillagerProfession> ARCHER = JOBS.register("archer",
        () -> new VillagerProfession(Component.translatable("profession.livingvillages.archer"),
            site -> site.is(PoiTypes.FLETCHER), site -> false,
            ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMap.ofEntries()));

    private static final java.util.Map<Trade, DeferredHolder<VillagerProfession, VillagerProfession>> TRADES =
        new java.util.EnumMap<>(Trade.class);

    static {
        for (var trade : Trade.values()) {
            TRADES.put(trade, registerJob(trade.id(), trade.workSiteId(), trade::station));
        }
    }

    private static DeferredHolder<VillagerProfession, VillagerProfession> registerJob(
            String profession, String stationName, java.util.function.Supplier<Block> station) {
        var type = SITES.register(stationName,
            () -> new PoiType(Set.copyOf(station.get().getStateDefinition().getPossibleStates()), 1, 1));
        return JOBS.register(profession, () -> new VillagerProfession(
            Component.translatable("profession.livingvillages." + profession),
            site -> site.is(type.key()), site -> site.is(type.key()),
            ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMap.ofEntries()));
    }

    static Block fieldComposter() { return FIELD_COMPOSTER.get(); }

    static Trade trade(Villager villager) {
        for (var entry : TRADES.entrySet()) {
            if (villager.getVillagerData().profession().is(entry.getValue().key())) return entry.getKey();
        }
        return null;
    }

    static boolean archer(Villager villager) {
        return villager.getVillagerData().profession().is(ARCHER.key());
    }

    static void appoint(Villager resident, VillageHouse.Role role) {
        var job = role == VillageHouse.Role.ARCHER ? ARCHER : JOB;
        resident.setVillagerData(resident.getVillagerData().withProfession(resident.registryAccess(), job.key()));
    }

    /** Подключает реестры к шине событий мода.
     * @param bus шина NeoForge для этого мода
     */
    public LivingVillages(IEventBus bus) {
        bus.addListener(LivingVillages::creativeTab);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LivingVillages::spawnAppearance);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        WorkDisplay.register(bus);
        SITES.register(bus);
        JOBS.register(bus);
        if (Boolean.getBoolean("livingvillages.tests")) WorkerTests.install(bus);
    }

    private static void creativeTab(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(POST.get());
            event.accept(FIELD_COMPOSTER.get());
        }
    }

    private static void spawnAppearance(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
            || !(event.getEntity() instanceof Villager villager)
            || villager.getSpawnType() != net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE
            || villager.getPersistentData().contains("livingvillagesEgg")) return;
        var type = net.minecraft.world.entity.npc.villager.VillagerType.byBiome(level.getBiome(villager.blockPosition()));
        villager.setVillagerData(villager.getVillagerData().withType(level.registryAccess().getOrThrow(type)));
        villager.setVillagerDataFinalized(true);
        villager.getPersistentData().putBoolean("livingvillagesEgg", true);
    }

    static boolean isWorker(Villager villager) {
        return villager.getVillagerData().profession().is(JOB.key());
    }
}
