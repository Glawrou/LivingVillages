package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.neoforge.attachment.AttachmentType;
import java.util.function.Supplier;

/** Синхронизирует только видимое состояние работника и координаты его хозяйства. */
final class Activity {
    private static final Supplier<AttachmentType<CompoundTag>> VIEW =
        WorkDisplay.registerView("activity", () -> AttachmentType.builder(() -> new CompoundTag())
            .sync(ByteBufCodecs.COMPOUND_TAG).build());

    static void init() {}

    static CompoundTag view(Villager worker) {
        var current = worker.getExistingDataOrNull(VIEW);
        return current == null ? new CompoundTag() : current;
    }

    static void set(CompoundTag data, String action) {
        data.putString("activity", action);
    }

    static String action(CompoundTag data) {
        return data.getStringOr("activity", "idle");
    }

    static String displayAction(CompoundTag data) {
        String current = action(data);
        return current.equals("idle") && data.getStringOr("blocked", "").startsWith("missing ") ? "waiting_materials" : current;
    }

    static void publish(Villager worker, CompoundTag data) {
        var previous = view(worker);
        String current = displayAction(data);
        if (action(previous).equals(current) && worker.tickCount % 10 != 0) return;
        var next = new CompoundTag();
        for (String key : new String[]{"activity", "plot", "rotation", "bench", "tier", "wood", "sleep", "facing", "packed", "boxes", "blocked", "villageColor", "trade", "masonry"}) {
            if (data.contains(key)) next.put(key, data.get(key).copy());
        }
        Blueprint.copyCatalog(data, next);
        set(next, current);
        if (data.contains("carryingBench")) next.remove("bench");
        if (data.contains("plot")) {
            if (data.contains("yardCargo")) next.putLongArray("stores", new long[0]);
            else if (data.contains("boxes")) {
                long[] boxes = new long[TemporaryStorage.count(data)];
                for (int i = 0; i < boxes.length; i++) boxes[i] = TemporaryStorage.position(data, i).asLong();
                next.putLongArray("stores", boxes);
            } else if (worker.level() instanceof net.minecraft.server.level.ServerLevel level) {
                var storage = new PersonalStorage(level, worker);
                next.putLongArray("stores", HouseSites.stores(data).stream().filter(pos -> storage.at(pos) != null)
                    .mapToLong(BlockPos::asLong).toArray());
            }
            if (data.getIntOr("tier", 0) > 0 && !data.contains("sleep")) {
                var beds = Blueprint.current(data).beds();
                if (data.contains("assignedBed")) next.putLong("sleep", data.getLongOr("assignedBed", 0));
                else if (!beds.isEmpty()) next.putLong("sleep", PlotLayout.of(data).origin().offset(beds.getFirst()).asLong());
            }
        }
        if (data.contains("unreachable")) next.putString("blocked", "no path");
        if (!next.equals(previous)) worker.setData(VIEW, next);
    }
}
