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
    private final Map<BlockPos, Lease> targets = new HashMap<>();
    private record Lease(UUID owner, long expires) {}

    private Plots(CompoundTag records) {
        this.records = records;
    }

    static Plots of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    boolean reserve(UUID owner, BlockPos pos) {
        if (records.contains(owner.toString())) return false;
        for (String key : records.keySet()) {
            BlockPos other = BlockPos.of(records.getLongOr(key, 0));
            if (Math.abs(other.getX() - pos.getX()) < 12 && Math.abs(other.getZ() - pos.getZ()) < 16) return false;
        }
        records.putLong(owner.toString(), pos.asLong());
        setDirty();
        return true;
    }

    boolean protectedAt(BlockPos pos) {
        for (String key : records.keySet()) {
            BlockPos p = BlockPos.of(records.getLongOr(key, 0));
            int x = pos.getX() - p.getX(), z = pos.getZ() - p.getZ();
            if (x >= 0 && x < 12 && z >= 0 && z < 16) return true;
        }
        return false;
    }

    boolean claim(UUID owner, BlockPos target, long now) {
        Lease current = targets.get(target);
        if (current != null && current.expires > now && !current.owner.equals(owner)) return false;
        targets.put(target, new Lease(owner, now + 200));
        if (targets.size() > 64) targets.values().removeIf(lease -> lease.expires <= now);
        return true;
    }

    void release(UUID owner) {
        targets.values().removeIf(lease -> lease.owner.equals(owner));
    }
}
