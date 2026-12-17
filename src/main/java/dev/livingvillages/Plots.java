package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

final class Plots extends SavedData {
    private static final SavedDataType<Plots> TYPE = new SavedDataType<>(
        Identifier.parse("livingvillages:plots"), () -> new Plots(new CompoundTag()),
        CompoundTag.CODEC.xmap(Plots::new, plots -> plots.records.copy()));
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
        this.records = records;
    }

    private void connect(ServerLevel level) {
        walking = WalkingMap.attach(level);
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
        if (!records.contains(owner.toString()) || !data.contains("bench")) return;
        var estate = new CompoundTag();
        for (String key : List.of("plot", "bench", "tier", "wood", "rotation", "building", "target", "moving", "remove",
            "grade", "gradeSeed", "cutCount", "earthIndex", "earthTime", "boxes", "temporaryLeft", "fitted", "yardCargo", "stationCargo", "cargoTable", "expand", "packed", "differential", "dig")) {
            if (data.contains(key)) estate.put(key, data.get(key).copy());
        }
        estate.putString("owner", owner.toString());
        records.put("vacant:" + data.getLongOr("bench", 0), estate);
        setDirty();
    }

    void inherit(UUID owner, CompoundTag data, ServerLevel level) {
        if (!data.contains("bench") || data.contains("plot")) return;
        String key = "vacant:" + data.getLongOr("bench", 0);
        if (!records.contains(key)) return;
        var estate = records.getCompoundOrEmpty(key);
        String previous = estate.getStringOr("owner", "");
        var plot = BlockPos.of(estate.getLongOr("plot", 0));
        var positions = new ArrayList<BlockPos>();
        if (!estate.contains("packed") || estate.contains("differential")) positions.addAll(HouseSites.stores(estate));
        for (int i = 0; i < TemporaryStorage.count(estate); i++) positions.add(TemporaryStorage.position(estate, i));
        if (positions.stream().anyMatch(pos -> !level.isLoaded(pos))) return;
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
        setDirty();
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
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (lot.overlaps(layout(key))) return false;
        }
        return true;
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

    boolean allowsHarvest(BlockPos pos, UUID clearingOwner) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (layout(key).contains(pos)) return clearingOwner != null && key.equals(clearingOwner.toString());
        }
        return true;
    }

    UUID ownerAt(BlockPos pos) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:") || key.equals("turns")) continue;
            if (layout(key).contains(pos)) return UUID.fromString(key);
        }
        return null;
    }

    boolean plantingSpace(BlockPos pos) {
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
