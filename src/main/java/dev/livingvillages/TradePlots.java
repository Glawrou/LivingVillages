package dev.livingvillages;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Хранит рабочие чанки новых профессий отдельно от участков домов. */
final class TradePlots {
    private static final int SIZE = 16;
    private final CompoundTag claims;
    private final CompoundTag houses;
    private final CompoundTag estates;
    private final Runnable changed;

    TradePlots(CompoundTag claims, Runnable changed) {
        this.claims = claims;
        houses = claims.getCompoundOrEmpty("houses");
        claims.remove("houses");
        estates = claims.getCompoundOrEmpty("estates");
        claims.remove("estates");
        this.changed = changed;
    }

    CompoundTag save() {
        var saved = claims.copy();
        saved.put("houses", houses.copy());
        saved.put("estates", estates.copy());
        return saved;
    }

    record Home(BlockPos origin, int width) {
        boolean overlaps(int minX, int minZ, int maxX, int maxZ) {
            return origin.getX() <= maxX && origin.getX() + width - 1 >= minX
                && origin.getZ() <= maxZ && origin.getZ() + width - 1 >= minZ;
        }

        boolean loaded(ServerLevel level) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + width - 1) >> 4; z++) {
                for (int x = origin.getX() >> 4; x <= (origin.getX() + width - 1) >> 4; x++) {
                    if (level.getChunkSource().getChunkNow(x, z) == null) return false;
                }
            }
            return true;
        }
    }

    Home home(UUID owner) {
        var tag = houses.getCompoundOrEmpty(owner.toString());
        return tag.contains("pos") ? new Home(BlockPos.of(tag.getLongOr("pos", 0)), tag.getIntOr("width", 9)) : null;
    }

    void vacate(UUID owner, CompoundTag data) {
        String key = owner.toString();
        if (!houses.contains(key)) return;
        var estate = new CompoundTag();
        for (String field : java.util.List.of("plot", "tier", "trade", "rotation", "bench", "assignedBed", "wood",
                "masonry", "village", "villageColor", "tradeProject", "quarryRow", "quarryCell", "fieldCell")) {
            if (data.contains(field)) estate.put(field, data.get(field).copy());
        }
        var project = estate.getCompoundOrEmpty("tradeProject");
        project.remove("builder");
        project.remove("lease");
        estates.put(key, estate);
        changed.run();
    }

    boolean inherit(ServerLevel level, net.minecraft.world.entity.npc.villager.Villager resident, CompoundTag data, Trade trade) {
        String previous = null;
        double closest = 40 * 40;
        for (String key : estates.keySet()) {
            var estate = estates.getCompoundOrEmpty(key);
            if (Trade.of(estate) != trade) continue;
            var origin = BlockPos.of(estate.getLongOr("plot", 0));
            double distance = origin.distToCenterSqr(resident.position());
            if (distance >= closest || !new Home(origin, trade.width()).loaded(level)) continue;
            closest = distance;
            previous = key;
        }
        if (previous == null) return false;
        String successor = resident.getStringUUID();
        data.merge(estates.getCompoundOrEmpty(previous));
        estates.remove(previous);
        houses.put(successor, houses.getCompoundOrEmpty(previous));
        houses.remove(previous);
        if (claims.contains(previous)) {
            claims.putLong(successor, claims.getLongOr(previous, 0));
            claims.remove(previous);
        }
        if (data.getIntOr("tier", 0) > 0) {
            for (var chest : HouseSites.allStores(data)) PersonalStorage.inherit(level, chest, previous, successor);
            Workplace.bind(resident, level, data, BlockPos.of(data.getLongOr("bench", 0)));
            Plots.of(level).villages().registerTradeHouse(PlotLayout.of(data).origin(), data, resident.getUUID());
        }
        var project = data.getCompoundOrEmpty("tradeProject");
        if (project.contains("target")) {
            var origin = PlotLayout.of(data).origin();
            for (var part : Blueprint.series(data).at(project.getIntOr("target", 1)).chests())
                PersonalStorage.inherit(level, origin.offset(part.offset()), previous, successor);
        }
        changed.run();
        return true;
    }

    boolean reserveHome(UUID owner, ServerLevel level, Plots plots, Home home) {
        var corner = home.origin();
        var end = corner.offset(home.width() - 1, 0, home.width() - 1);
        if (houses.contains(owner.toString()) || !home.loaded(level)
            || !level.getWorldBorder().isWithinBounds(corner) || !level.getWorldBorder().isWithinBounds(end)
            || intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            || plots.hasHouseIn(corner.getX(), corner.getZ(), end.getX(), end.getZ())) return false;
        var tag = new CompoundTag();
        tag.putLong("pos", corner.asLong());
        tag.putInt("width", home.width());
        houses.put(owner.toString(), tag);
        changed.run();
        return true;
    }

    private BlockPos origin(String owner) {
        return BlockPos.of(claims.getLongOr(owner, 0));
    }

    BlockPos work(UUID owner) {
        return claims.contains(owner.toString()) ? origin(owner.toString()) : null;
    }

    boolean intersects(int minX, int minZ, int maxX, int maxZ) {
        for (String id : claims.keySet()) {
            if (new Home(origin(id), SIZE).overlaps(minX, minZ, maxX, maxZ)) return true;
        }
        for (String id : houses.keySet()) {
            var tag = houses.getCompoundOrEmpty(id);
            if (new Home(BlockPos.of(tag.getLongOr("pos", 0)), tag.getIntOr("width", 9))
                .overlaps(minX, minZ, maxX, maxZ)) return true;
        }
        return false;
    }

    boolean covers(BlockPos pos) {
        return intersects(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
    }

    UUID houseOwner(BlockPos pos) {
        for (String id : houses.keySet()) {
            var tag = houses.getCompoundOrEmpty(id);
            var home = new Home(BlockPos.of(tag.getLongOr("pos", 0)), tag.getIntOr("width", 9));
            if (home.overlaps(pos.getX(), pos.getZ(), pos.getX(), pos.getZ())) return UUID.fromString(id);
        }
        return null;
    }

    boolean reserve(UUID owner, ServerLevel level, Plots plots, BlockPos corner) {
        if (claims.contains(owner.toString()) || !level.isLoaded(corner)) return false;
        var end = corner.offset(SIZE - 1, 0, SIZE - 1);
        if (!level.getWorldBorder().isWithinBounds(corner) || !level.getWorldBorder().isWithinBounds(end)
            || intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            || plots.hasHouseIn(corner.getX(), corner.getZ(), end.getX(), end.getZ())) return false;
        claims.putLong(owner.toString(), corner.asLong());
        changed.run();
        return true;
    }
}
