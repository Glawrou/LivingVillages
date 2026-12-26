package dev.livingvillages;

import com.google.common.collect.ImmutableSet;
import dev.livingvillages.diagnostics.ResidentDiagnosticsConfig;
import dev.livingvillages.gametest.WorkerTests;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.guard.GuardPost;
import dev.livingvillages.resident.voice.ResidentVoiceConfig;
import dev.livingvillages.trade.Trade;
import dev.livingvillages.village.VillageHouse;
import dev.livingvillages.workstation.Workstations;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/// Регистрирует профессию и рабочее место с единственным владельцем.
@Mod("livingvillages")
public final class LivingVillages {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("livingvillages");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("livingvillages");
    private static final Workstations WORKSTATIONS = new Workstations(BLOCKS, ITEMS);

    /// Возвращает зарегистрированные рабочие блоки профессий.
    /// @return Доступ к блокам после их регистрации в NeoForge.
    public static Workstations workstations() {
        return WORKSTATIONS;
    }
    private static final net.neoforged.neoforge.registries.DeferredBlock<GuardPost> POST = BLOCKS.registerBlock("guard_post", GuardPost::new,
        () -> net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));
    private static final DeferredRegister<PoiType> SITES =
        DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "livingvillages");
    private static final DeferredRegister<VillagerProfession> JOBS =
        DeferredRegister.create(Registries.VILLAGER_PROFESSION, "livingvillages");
    private static final DeferredHolder<PoiType, PoiType> CHOPPING = site("chopping_block", WORKSTATIONS::chopping);
    private static final DeferredHolder<PoiType, PoiType> WHEAT_MORTAR = site("wheat_mortar", WORKSTATIONS::wheat);
    private static final DeferredHolder<PoiType, PoiType> MINER_BENCH = site("miner_workbench", WORKSTATIONS::miner);
    private static final DeferredHolder<PoiType, PoiType> OLD_WORKBENCH = site("workbench", () -> Blocks.CRAFTING_TABLE);
    private static final DeferredHolder<PoiType, PoiType> OLD_FURNACE = site("furnace", () -> Blocks.FURNACE);
    private static final DeferredHolder<VillagerProfession, VillagerProfession> JOB =
        registerJob("lumberjack", OLD_WORKBENCH, CHOPPING);

    private static final DeferredHolder<VillagerProfession, VillagerProfession> ARCHER = JOBS.register("archer",
        () -> new VillagerProfession(Component.translatable("profession.livingvillages.archer"),
            site -> site.is(PoiTypes.FLETCHER), site -> false,
            ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMap.ofEntries()));

    private static final java.util.Map<Trade, DeferredHolder<VillagerProfession, VillagerProfession>> TRADES =
        new java.util.EnumMap<>(Trade.class);

    static {
        ITEMS.registerSimpleBlockItem(POST);
        var oldComposter = Identifier.parse("livingvillages:field_composter");
        BLOCKS.addAlias(oldComposter, Identifier.withDefaultNamespace("composter"));
        ITEMS.addAlias(oldComposter, Identifier.withDefaultNamespace("composter"));
        SITES.addAlias(oldComposter, PoiTypes.FARMER.identifier());
        TRADES.put(Trade.MINER, registerJob(Trade.MINER.id(), OLD_FURNACE, MINER_BENCH));
        TRADES.put(Trade.WHEAT_FARMER, JOBS.register(Trade.WHEAT_FARMER.id(),
            () -> new VillagerProfession(Component.translatable("profession.livingvillages.wheat_farmer"),
                site -> composterJob(site) || site.is(WHEAT_MORTAR.key()), site -> site.is(WHEAT_MORTAR.key()),
                ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMap.ofEntries())));
    }

    private static DeferredHolder<PoiType, PoiType> site(String name, java.util.function.Supplier<Block> station) {
        return SITES.register(name,
            () -> new PoiType(Set.copyOf(station.get().getStateDefinition().getPossibleStates()), 1, 1));
    }

    private static DeferredHolder<VillagerProfession, VillagerProfession> registerJob(String profession,
            DeferredHolder<PoiType, PoiType> legacy, DeferredHolder<PoiType, PoiType> current) {
        java.util.function.Predicate<Holder<PoiType>> workstation = site -> site.is(legacy.key()) || site.is(current.key());
        return JOBS.register(profession, () -> new VillagerProfession(
            Component.translatable("profession.livingvillages." + profession),
            workstation, site -> site.is(current.key()),
            ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMap.ofEntries()));
    }

    static boolean composterJob(Holder<PoiType> site) {
        return site.is(PoiTypes.FARMER);
    }

    /// Проверяет, относится ли рабочий POI к прежней станции профессии.
    /// @param site Тип POI рабочего места.
    /// @return true для устаревшего типа рабочего места.
    public static boolean obsoleteJobSite(Holder<PoiType> site) {
        return composterJob(site) || site.is(OLD_WORKBENCH.key()) || site.is(OLD_FURNACE.key());
    }

    /// Устанавливает жителю профессию Minecraft для выбранной работы или роли.
    /// @param resident Житель, участвующий в операции.
    /// @param trade Профессия ремесленника.
    public static void appoint(Villager resident, Trade trade) {
        var job = TRADES.get(trade);
        resident.setVillagerData(resident.getVillagerData().withProfession(resident.registryAccess(), job.key()));
    }

    /// Определяет, к какой ремесленной профессии относится житель.
    /// @param villager Проверяемый житель.
    /// @return Ремесленная профессия или null.
    public static Trade trade(Villager villager) {
        for (var entry : TRADES.entrySet()) {
            if (villager.getVillagerData().profession().is(entry.getValue().key())) return entry.getKey();
        }
        return null;
    }

    /// Проверяет, выполняет ли житель роль лучника.
    /// @param villager Проверяемый житель.
    /// @return true для жителя с профессией лучника мода.
    public static boolean archer(Villager villager) {
        return villager.getVillagerData().profession().is(ARCHER.key());
    }

    /// Устанавливает жителю профессию Minecraft для выбранной работы или роли.
    /// @param resident Житель, участвующий в операции.
    /// @param role Роль жителя или дома.
    public static void appoint(Villager resident, VillageHouse.Role role) {
        var job = role == VillageHouse.Role.ARCHER ? ARCHER : JOB;
        resident.setVillagerData(resident.getVillagerData().withProfession(resident.registryAccess(), job.key()));
    }

    /// Подключает реестры и настройки мода.
    /// @param bus шина NeoForge для этого мода
    /// @param container контейнер настроек мода
    public LivingVillages(IEventBus bus, ModContainer container) {
        ResidentVoiceConfig.register(container);
        ResidentDiagnosticsConfig.register(container);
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
            event.accept(WORKSTATIONS.chopping());
            event.accept(WORKSTATIONS.wheat());
            event.accept(WORKSTATIONS.miner());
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

    /// Проверяет, назначена ли жителю поддерживаемая профессия.
    /// @param villager Проверяемый житель.
    /// @return true для работника Living Villages.
    public static boolean isWorker(Villager villager) {
        return villager.getVillagerData().profession().is(JOB.key());
    }
}
