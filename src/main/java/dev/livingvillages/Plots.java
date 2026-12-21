package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid = "livingvillages")
final class Plots extends SavedData {
    private static final Map<ServerLevel, Villages> ACTIVE = new WeakHashMap<>();

    static VillageStock stock(ServerLevel level) {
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

    static void invalidateStore(ServerLevel level, BlockPos pos) {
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

    GuardRoster posts() { return posts; }
    TradePlots tradePlots() { return tradePlots; }
    private final CompoundTag records;
    private final Map<UUID, TreeSurvey> surveys = new LinkedHashMap<>();
    private WalkingMap walking;

    WalkingMap walking() { return walking; }

    private final FireWatch fires = new FireWatch();
    private long nextExpiry;

    FireWatch fires() { return fires; }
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

    Villages villages() { return villages; }

    VillageHouse.Vacancy archerVacancy(BlockPos station) {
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

    static Plots of(ServerLevel level) {
        var plots = level.getDataStorage().computeIfAbsent(TYPE);
        if (plots.walking == null) plots.connect(level);
        return plots;
    }

    void vacate(UUID owner, CompoundTag data) {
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

    enum Inheritance { READY, WAITING, OCCUPIED }

    Inheritance inherit(UUID owner, CompoundTag data, ServerLevel level) {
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

    boolean inheritHome(UUID owner, CompoundTag data, ServerLevel level) {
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

    boolean owns(UUID owner, BlockPos pos) {
        return records.contains(owner.toString()) && records.getLongOr(owner.toString(), 0) == pos.asLong();
    }

    private PlotLayout layout(String id) {
        return new PlotLayout(BlockPos.of(records.getLongOr(id, 0)), records.getCompoundOrEmpty("turns").getIntOr(id, 0));
    }

    private CompoundTag turns() {
        if (!records.contains("turns")) records.put("turns", new CompoundTag());
        return records.getCompoundOrEmpty("turns");
    }

    boolean reserve(UUID owner, BlockPos pos) {
        return reserve(owner, new PlotLayout(pos, 0));
    }

    boolean reserve(UUID owner, PlotLayout lot) {
        if (!available(owner, lot)) return false;
        records.putLong(owner.toString(), lot.origin().asLong());
        turns().putInt(owner.toString(), lot.turn());
        walking.add(lot);
        setDirty();
        return true;
    }

    boolean available(UUID owner, PlotLayout lot) {
        if (records.contains(owner.toString())) return false;
        var front = lot.at(0, 0, 0);
        var back = lot.at(PlotLayout.SIZE - 1, 0, PlotLayout.SIZE + PlotLayout.CELL - 1);
        return !hasHouseIn(lot.minX(), lot.minZ(), lot.maxX(), lot.maxZ())
            && !villages.roads().intersects(Math.min(front.getX(), back.getX()), Math.min(front.getZ(), back.getZ()),
                Math.max(front.getX(), back.getX()), Math.max(front.getZ(), back.getZ()))
            && !tradePlots.intersects(lot.minX(), lot.minZ(), lot.maxX(), lot.maxZ());
    }

    boolean hasHouseIn(int minX, int minZ, int maxX, int maxZ) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            var lot = layout(key);
            if (lot.minX() <= maxX && lot.maxX() >= minX && lot.minZ() <= maxZ && lot.maxZ() >= minZ) return true;
        }
        return false;
    }

    boolean cancelSurvey(UUID owner, PlotLayout lot) {
        if (!owns(owner, lot.origin())) return false;
        records.remove(owner.toString());
        turns().remove(owner.toString());
        walking.remove(lot);
        setDirty();
        return true;
    }

    boolean protectedAt(BlockPos pos) {
        return !allowsHarvest(pos, null);
    }

    boolean roadAllowed(BlockPos pos) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            var lot = layout(key);
            if (lot.contains(pos)) return lot.roadContains(pos.getX(), pos.getZ());
        }
        return !tradePlots.covers(pos);
    }

    boolean allowsHarvest(BlockPos pos, UUID clearingOwner) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (layout(key).contains(pos)) return clearingOwner != null && key.equals(clearingOwner.toString());
        }
        return tradePlots.allowsHarvest(pos, clearingOwner);
    }

    UUID ownerAt(BlockPos pos) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (layout(key).contains(pos)) return UUID.fromString(key);
        }
        return null;
    }

    boolean plantingSpace(BlockPos pos) {
        if (tradePlots.covers(pos) || villages.roads().near(pos, 5)) return false;
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            var lot = layout(key);
            if (lot.near(pos, 5)) return false;
        }
        return true;
    }

    void survey(UUID owner, TreeSurvey survey) {
        if (surveys.size() >= 128) surveys.remove(surveys.keySet().iterator().next());
        surveys.put(owner, survey);
    }

    TreeSurvey survey(UUID owner) {
        return surveys.get(owner);
    }

    void finishSurvey(UUID owner) {
        surveys.remove(owner);
    }

    boolean claim(UUID owner, BlockPos target, long now) {
        Lease current = targets.get(target);
        if (current != null && current.expires > now && !current.owner.equals(owner)) return false;
        targets.put(target, new Lease(owner, now + 200));
        if (now >= nextExpiry) {
            targets.values().removeIf(lease -> lease.expires <= now);
            nextExpiry = now + 200;
        }
        return true;
    }

    void release(UUID owner) {
        surveys.remove(owner);
        targets.values().removeIf(lease -> lease.owner.equals(owner));
    }
}
