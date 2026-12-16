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
    private long nextExpiry;
    private final Map<BlockPos, Lease> targets = new HashMap<>();
    private record Lease(UUID owner, long expires) {}

    private Plots(CompoundTag records) {
        this.records = records;
    }

    static Plots of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    void vacate(UUID owner, CompoundTag data) {
        release(owner);
        if (!records.contains(owner.toString()) || !data.contains("bench")) return;
        var estate = new CompoundTag();
        for (String key : List.of("plot", "bench", "tier", "wood", "rotation", "building", "target", "moving", "remove",
            "grade", "cutCount", "earthIndex", "earthTime", "boxes", "expand")) {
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
        positions.add(plot.offset(3, 0, 10));
        for (int i = 0; i < TemporaryStorage.count(estate); i++) positions.add(TemporaryStorage.position(plot, i));
        if (positions.stream().anyMatch(pos -> !level.isLoaded(pos))) return;
        for (var pos : positions) {
            var box = level.getBlockEntity(pos);
            if (box != null && previous.equals(box.getPersistentData().getStringOr("livingvillages", ""))) {
                box.getPersistentData().putString("livingvillages", owner.toString());
                box.setChanged();
            }
        }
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

    boolean reserve(UUID owner, BlockPos pos) {
        if (records.contains(owner.toString())) return false;
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:")) continue;
            BlockPos other = BlockPos.of(records.getLongOr(key, 0));
            if (Math.abs(other.getX() - pos.getX()) < 12 && Math.abs(other.getZ() - pos.getZ()) < 16) return false;
        }
        records.putLong(owner.toString(), pos.asLong());
        setDirty();
        return true;
    }

    boolean protectedAt(BlockPos pos) {
        for (String key : records.keySet()) {
            if (key.startsWith("vacant:")) continue;
            BlockPos p = BlockPos.of(records.getLongOr(key, 0));
            int x = pos.getX() - p.getX(), z = pos.getZ() - p.getZ();
            if (x >= 0 && x < 12 && z >= 0 && z < 16) return true;
        }
        return false;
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
