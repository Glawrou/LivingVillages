package dev.livingvillages.village;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.construction.TemporaryStorage;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.navigation.WalkingMap;
import dev.livingvillages.resident.guard.GuardRoster;
import dev.livingvillages.resident.safety.FireWatch;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.VillageStock;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/// Сохраняет участки, деревни, дороги и рабочие заявки серверного измерения.
@net.neoforged.fml.common.EventBusSubscriber(modid = "livingvillages")
public final class Plots extends SavedData {
    private static final Map<ServerLevel, Villages> ACTIVE = new WeakHashMap<>();

    /// Ищет уже открытый индекс припасов в указанном измерении.
    /// @param level Серверное измерение.
    /// @return Индекс запасов деревень или null до загрузки реестра.
    public static VillageStock stock(ServerLevel level) {
        var villages = ACTIVE.get(level);
        return villages == null ? null : villages.stock();
    }

    @net.neoforged.bus.api.SubscribeEvent
    static void finishTick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var villages = ACTIVE.get(level);
        if (villages == null) return;
        villages.stock().refreshPending(level);
        villages.meetings().finishTick(level);
        if (level.getGameTime() % 40 == 0) villages.replanOldRoads(level, of(level));
    }

    /// Отмечает содержимое сундука для повторного считывания.
    /// @param level Серверное измерение.
    /// @param pos Позиция блока в мире.
    public static void invalidateStore(ServerLevel level, BlockPos pos) {
        var stock = stock(level);
        if (stock != null) stock.invalidate(pos);
    }
    private static final SavedDataType<Plots> TYPE = new SavedDataType<>(
        Identifier.parse("livingvillages:plots"), () -> new Plots(new CompoundTag()),
        CompoundTag.CODEC.xmap(Plots::new, Plots::save));
    private final CompoundTag villageData;
    private final Villages villages;
    private final GuardRoster posts;
    private final TradePlots tradePlots;

    /// Предоставляет реестр постов лучников.
    /// @return Реестр постов измерения.
    public GuardRoster posts() { return posts; }
    /// Предоставляет реестр домов и работ ремесленников.
    /// @return Реестр участков ремесленников.
    public TradePlots tradePlots() { return tradePlots; }
    private final CompoundTag records;
    private final Map<UUID, TreeSurvey> surveys = new LinkedHashMap<>();
    private WalkingMap walking;

    /// Предоставляет карту проходимости измерения.
    /// @return Карта оценок пеших клеток.
    public WalkingMap walking() { return walking; }

    private final FireWatch fires = new FireWatch();
    private long nextExpiry;

    /// Предоставляет журнал наблюдения за пожарами.
    /// @return Служба наблюдения за пожарами измерения.
    public FireWatch fires() { return fires; }
    private final Map<BlockPos, Lease> targets = new HashMap<>();
    private record Lease(UUID owner, long expires) {}

    private Plots(CompoundTag records) {
        tradePlots = new TradePlots(records.getCompoundOrEmpty("tradePlots"), this::setDirty);
        records.remove("tradePlots");
        posts = new GuardRoster(records.getCompoundOrEmpty("posts"), this::setDirty);
        records.remove("posts");
        villageData = records.getCompoundOrEmpty("villages");
        records.remove("villages");
        villages = new Villages(villageData, this::setDirty);
        this.records = records;
    }

    private CompoundTag save() {
        var saved = records.copy();
        saved.put("posts", posts.save());
        saved.put("villages", villageData.copy());
        saved.put("tradePlots", tradePlots.save());
        return saved;
    }

    /// Предоставляет записи деревень измерения.
    /// @return Реестр деревень.
    public Villages villages() { return villages; }

    /// Ищет свободный дом лучника по рабочему месту.
    /// @param station Позиция рабочего места лучника.
    /// @return Свободный дом или null.
    public VillageHouse.Vacancy archerVacancy(BlockPos station) {
        var owner = ownerAt(station);
        return owner == null ? null : villages.archerVacancy(layout(owner.toString()).origin(), station);
    }

    private void connect(ServerLevel level) {
        ACTIVE.put(level, villages);
        villages.restoreCenters(level);
        walking = WalkingMap.attach(level);
        walking.useRoads(villages.roads());
        for (String key : records.keySet()) {
            if (!key.startsWith("vacant:") && !key.equals("turns")) walking.add(layout(key));
        }
        walking.finishLoading();
    }

    /// Загружает реестр участков измерения и подготавливает связанные индексы.
    /// @param level Серверное измерение.
    /// @return Реестр участков измерения.
    public static Plots of(ServerLevel level) {
        var plots = level.getDataStorage().computeIfAbsent(TYPE);
        if (plots.walking == null) plots.connect(level);
        return plots;
    }

    /// Освобождает участок лесоруба и сохраняет хозяйство для наследования.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    public void vacate(UUID owner, CompoundTag data) {
        release(owner);
        villages.release(owner, data);
        if (!records.contains(owner.toString()) || !data.contains("bench")) return;
        var estate = new CompoundTag();
        for (String key : List.of("plot", "bench", "tier", "wood", "village", "rotation", "building", "target", "moving", "remove",
            "grade", "gradeSeed", "cutCount", "earthIndex", "earthTime", "boxes", "temporaryLeft", "fitted", "yardCargo",
            "stationCargo", "cargoTable", "expand", "packed", "differential", "dig", "benchTarget", "carryingBench", "benchTicks",
            "woodenBench", "benchFacing", "haul")) {
            if (data.contains(key)) estate.put(key, data.get(key).copy());
        }
        Blueprint.copyCatalog(data, estate);
        estate.putString("owner", owner.toString());
        records.put("vacant:" + data.getLongOr("bench", 0), estate);
        setDirty();
    }

    /// Способ передачи рабочего места и участка при смене хозяина.
    public enum Inheritance {
        /// Рабочее место доступно.
        READY,
        /// Передача отложена до готовности хозяйства.
        WAITING,
        /// Рабочее место уже закреплено.
        OCCUPIED
    }

    /// Пытается передать свободный участок вместе с рабочим местом.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    /// @param level Серверное измерение.
    /// @return Итог наследования.
    public Inheritance inherit(UUID owner, CompoundTag data, ServerLevel level) {
        if (!data.contains("bench") || data.contains("plot")) return Inheritance.READY;
        long bench = data.getLongOr("bench", 0);
        String key = "vacant:" + bench;
        if (!records.contains(key)) {
            UUID other = ownerAt(BlockPos.of(bench));
            if (other != null && !other.equals(owner) && villages.isWorkstation(layout(other.toString()).origin(), bench))
                return Inheritance.OCCUPIED;
            return Inheritance.READY;
        }
        var plot = BlockPos.of(records.getCompoundOrEmpty(key).getLongOr("plot", 0));
        if (villages.hasLumberjack(plot, owner)) return Inheritance.OCCUPIED;
        return transfer(owner, data, level, key);
    }

    /// Пытается передать свободный дом, который подходит работнику.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    /// @param level Серверное измерение.
    /// @return true, если дом назначен работнику.
    public boolean inheritHome(UUID owner, CompoundTag data, ServerLevel level) {
        long plot = data.getLongOr("plot", 0);
        for (String key : records.keySet()) {
            if (!key.startsWith("vacant:")) continue;
            var estate = records.getCompoundOrEmpty(key);
            if (estate.contains("plot") && estate.getLongOr("plot", 0) == plot)
                return transfer(owner, data, level, key) == Inheritance.READY;
        }
        return false;
    }

    private Inheritance transfer(UUID owner, CompoundTag data, ServerLevel level, String key) {
        var estate = records.getCompoundOrEmpty(key);
        Blueprint.migrateCatalog(estate);
        String previous = estate.getStringOr("owner", "");
        var plot = BlockPos.of(estate.getLongOr("plot", 0));
        if (!villages.canInherit(plot, owner)) return Inheritance.WAITING;
        var positions = new ArrayList<BlockPos>();
        if (!estate.contains("packed") || estate.contains("differential")) positions.addAll(HouseSites.allStores(estate));
        for (int i = 0; i < TemporaryStorage.count(estate); i++) positions.add(TemporaryStorage.position(estate, i));
        if (positions.stream().anyMatch(pos -> !level.isLoaded(pos))) return Inheritance.WAITING;
        for (var pos : positions) {
            PersonalStorage.inherit(level, pos, previous, owner.toString());
        }
        turns().remove(previous);
        turns().putInt(owner.toString(), estate.getIntOr("rotation", 0));
        records.remove(previous);
        records.remove(key);
        records.putLong(owner.toString(), plot.asLong());
        estate.remove("owner");
        data.merge(estate);
        Blueprint.copyCatalog(estate, data);
        setDirty();
        return Inheritance.READY;
    }

    /// Проверяет запись о владельце участка.
    /// @param owner Идентификатор владельца.
    /// @param pos Позиция блока в мире.
    /// @return true, если участок записан за указанным владельцем.
    public boolean owns(UUID owner, BlockPos pos) {
        return records.contains(owner.toString()) && records.getLongOr(owner.toString(), 0) == pos.asLong();
    }

    private PlotLayout layout(String id) {
        return new PlotLayout(BlockPos.of(records.getLongOr(id, 0)), records.getCompoundOrEmpty("turns").getIntOr(id, 0));
    }

    private CompoundTag turns() {
        if (!records.contains("turns")) records.put("turns", new CompoundTag());
        return records.getCompoundOrEmpty("turns");
    }

    /// Закрепляет участок за владельцем при отсутствии конфликта.
    /// @param owner Идентификатор владельца.
    /// @param pos Позиция блока в мире.
    /// @return true, если участок закреплён.
    public boolean reserve(UUID owner, BlockPos pos) {
        return reserve(owner, new PlotLayout(pos, 0));
    }

    /// Закрепляет участок за владельцем при отсутствии конфликта.
    /// @param owner Идентификатор владельца.
    /// @param lot Положение и поворот участка.
    /// @return true, если участок закреплён.
    public boolean reserve(UUID owner, PlotLayout lot) {
        if (!available(owner, lot)) return false;
        records.putLong(owner.toString(), lot.origin().asLong());
        turns().putInt(owner.toString(), lot.turn());
        walking.add(lot);
        setDirty();
        return true;
    }

    /// Проверяет возможность закрепить участок.
    /// @param owner Идентификатор владельца.
    /// @param lot Положение и поворот участка.
    /// @return true, если участок доступен указанному владельцу.
    public boolean available(UUID owner, PlotLayout lot) {
        if (records.contains(owner.toString())) return false;
        var front = lot.at(0, 0, 0);
        var back = lot.at(PlotLayout.SIZE - 1, 0, PlotLayout.SIZE + PlotLayout.CELL - 1);
        return !hasHouseIn(lot.minX(), lot.minZ(), lot.maxX(), lot.maxZ())
            && !villages.roads().intersects(Math.min(front.getX(), back.getX()), Math.min(front.getZ(), back.getZ()),
                Math.max(front.getX(), back.getX()), Math.max(front.getZ(), back.getZ()))
            && !tradePlots.intersects(lot.minX(), lot.minZ(), lot.maxX(), lot.maxZ());
    }

    /// Ищет защищённый жилой участок в горизонтальной области.
    /// @param minX Минимальная координата X включительно, в блоках.
    /// @param minZ Минимальная координата Z включительно, в блоках.
    /// @param maxX Максимальная координата X включительно, в блоках.
    /// @param maxZ Максимальная координата Z включительно, в блоках.
    /// @return true, если область занята хотя бы одним домом.
    public boolean hasHouseIn(int minX, int minZ, int maxX, int maxZ) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            var lot = layout(key);
            if (lot.minX() <= maxX && lot.maxX() >= minX && lot.minZ() <= maxZ && lot.maxZ() >= minZ) return true;
        }
        return false;
    }

    /// Отменяет резервирование выбранного участка на этапе разведки.
    /// @param owner Идентификатор владельца.
    /// @param lot Положение и поворот участка.
    /// @return true, если резервирование снято.
    public boolean cancelSurvey(UUID owner, PlotLayout lot) {
        if (!owns(owner, lot.origin())) return false;
        records.remove(owner.toString());
        turns().remove(owner.toString());
        walking.remove(lot);
        setDirty();
        return true;
    }

    /// Проверяет, защищён ли блок правилами участков.
    /// @param pos Позиция блока в мире.
    /// @return true, если блок защищён.
    public boolean protectedAt(BlockPos pos) {
        return !allowsHarvest(pos, null);
    }

    /// Проверяет, можно ли зарезервировать столбец под дорогу.
    /// @param pos Позиция блока в мире.
    /// @return true, если столбец доступен для дорожной сети.
    public boolean roadAllowed(BlockPos pos) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            var lot = layout(key);
            if (lot.contains(pos)) return lot.roadContains(pos.getX(), pos.getZ());
        }
        return !tradePlots.covers(pos);
    }

    /// Проверяет право на рубку в указанной клетке.
    /// @param pos Позиция блока в мире.
    /// @param clearingOwner Допустимый владелец расчистки или null.
    /// @return true, если клетка свободна для рубки или принадлежит расчистке указанного владельца.
    public boolean allowsHarvest(BlockPos pos, UUID clearingOwner) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (layout(key).contains(pos)) return clearingOwner != null && key.equals(clearingOwner.toString());
        }
        return tradePlots.allowsHarvest(pos, clearingOwner);
    }

    /// Ищет владельца участка, покрывающего указанную позицию.
    /// @param pos Позиция блока в мире.
    /// @return Идентификатор владельца или null.
    public UUID ownerAt(BlockPos pos) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (layout(key).contains(pos)) return UUID.fromString(key);
        }
        return null;
    }

    /// Проверяет, допускается ли посадка в указанной клетке.
    /// @param pos Позиция блока в мире.
    /// @return true, если клетка свободна для посадки.
    public boolean plantingSpace(BlockPos pos) {
        if (tradePlots.covers(pos) || villages.roads().near(pos, 5)) return false;
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            var lot = layout(key);
            if (lot.near(pos, 5)) return false;
        }
        return true;
    }

    /// Сохраняет незавершённое исследование дерева указанного работника.
    /// @param owner Идентификатор владельца.
    /// @param survey Исследование дерева, которое требуется запомнить.
    public void survey(UUID owner, TreeSurvey survey) {
        if (surveys.size() >= 128) surveys.remove(surveys.keySet().iterator().next());
        surveys.put(owner, survey);
    }

    /// Читает незавершённое исследование дерева.
    /// @param owner Идентификатор владельца.
    /// @return Исследование или null при отсутствии записи.
    public TreeSurvey survey(UUID owner) {
        return surveys.get(owner);
    }

    /// Убирает завершённое исследование дерева из оперативного состояния.
    /// @param owner Идентификатор владельца.
    public void finishSurvey(UUID owner) {
        surveys.remove(owner);
    }

    /// Временно закрепляет рабочую цель за жителем.
    /// @param owner Идентификатор владельца.
    /// @param target Цель в блоках мира.
    /// @param now Текущее время мира в игровых тактах.
    /// @return true, если цель удалось закрепить.
    public boolean claim(UUID owner, BlockPos target, long now) {
        Lease current = targets.get(target);
        if (current != null && current.expires > now && !current.owner.equals(owner)) return false;
        targets.put(target, new Lease(owner, now + 200));
        if (now >= nextExpiry) {
            targets.values().removeIf(lease -> lease.expires <= now);
            nextExpiry = now + 200;
        }
        return true;
    }

    /// Освобождает временные рабочие цели владельца.
    /// @param owner Идентификатор владельца.
    public void release(UUID owner) {
        surveys.remove(owner);
        targets.values().removeIf(lease -> lease.owner.equals(owner));
    }
}
