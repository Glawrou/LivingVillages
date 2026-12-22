package dev.livingvillages;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Хранит рабочие чанки новых профессий отдельно от участков домов. */
final class TradePlots {
    private static final int SIZE = 16;
    private final CompoundTag claims;
    private final CompoundTag fields;
    private final CompoundTag houses;
    private final CompoundTag estates;
    private final CompoundTag projects;
    private final Runnable changed;

    TradePlots(CompoundTag claims, Runnable changed) {
        this.claims = claims;
        fields = claims.getCompoundOrEmpty("fields");
        claims.remove("fields");
        houses = claims.getCompoundOrEmpty("houses");
        claims.remove("houses");
        estates = claims.getCompoundOrEmpty("estates");
        claims.remove("estates");
        projects = claims.getCompoundOrEmpty("projects");
        claims.remove("projects");
        this.changed = changed;
    }

    CompoundTag save() {
        var saved = claims.copy();
        saved.put("fields", fields.copy());
        saved.put("houses", houses.copy());
        saved.put("estates", estates.copy());
        saved.put("projects", projects.copy());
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

    record Project(UUID id, CompoundTag data) {
        CompoundTag work() { return data.getCompoundOrEmpty("tradeProject"); }
    }

    Project project(String id) {
        return projects.contains(id) ? new Project(UUID.fromString(id), projects.getCompoundOrEmpty(id)) : null;
    }

    List<Project> projects(String village) {
        return projects.keySet().stream().map(this::project)
            .filter(project -> village.equals(project.data().getStringOr("village", ""))).toList();
    }

    boolean discardUnstartedWheat(Project order, long now) {
        var work = order.work();
        if (Trade.of(order.data()) != Trade.WHEAT_FARMER || order.data().getBooleanOr("connectedSite", false)
            || work.getIntOr("from", 0) > 0 || work.contains("phase") || !work.getListOrEmpty("cargo").isEmpty()
            || work.getLongOr("lease", 0) > now)
            return false;
        projects.remove(order.id().toString());
        houses.remove(order.id().toString());
        claims.remove(order.id().toString());
        fields.remove(order.id().toString());
        changed.run();
        return true;
    }

    void startProject(UUID id, CompoundTag data) {
        projects.put(id.toString(), data);
        changed.run();
    }

    void queueLegacyStations(String village) {
        for (var key : List.copyOf(estates.keySet())) {
            var estate = estates.getCompoundOrEmpty(key);
            int tier = estate.getIntOr("tier", 0);
            if (tier == 0 || Workstations.woodenTrade(estate) || !village.equals(estate.getStringOr("village", ""))) continue;
            TradeOrders.offer(estate, tier, false);
            projects.put(key, estate);
            estates.remove(key);
            changed.run();
        }
    }

    void saveProject(Project project, boolean complete) {
        if (complete) {
            projects.remove(project.id().toString());
            project.data().remove("tradeProject");
            vacate(project.id(), project.data());
        }
        changed.run();
    }

    void vacate(UUID owner, CompoundTag data) {
        String key = owner.toString();
        if (!houses.contains(key)) return;
        var estate = new CompoundTag();
        for (String field : java.util.List.of("plot", "tier", "trade", "rotation", "bench", "assignedBed", "wood",
                "masonry", "village", "villageColor", "woodenTradeStation", "tradeProject",
                "quarryRow", "quarryCell", "quarryStairRow", "minerFurnace", "fieldCell", "fieldIndex", "fieldProgress")) {
            if (data.contains(field)) estate.put(field, data.get(field).copy());
        }
        var project = estate.getCompoundOrEmpty("tradeProject");
        project.remove("builder");
        project.remove("lease");
        Blueprint.copyCatalog(data, estate);
        estates.put(key, estate);
        changed.run();
    }

    boolean inherit(ServerLevel level, net.minecraft.world.entity.npc.villager.Villager resident, CompoundTag data, Trade trade) {
        return inherit(level, resident, data, trade, false);
    }

    boolean claimReady(ServerLevel level, net.minecraft.world.entity.npc.villager.Villager resident, CompoundTag data, Trade trade) {
        return inherit(level, resident, data, trade, true);
    }

    private boolean inherit(ServerLevel level, net.minecraft.world.entity.npc.villager.Villager resident,
            CompoundTag data, Trade trade, boolean readyOnly) {
        String previous = null;
        double closest = 40 * 40;
        for (String key : estates.keySet()) {
            var estate = estates.getCompoundOrEmpty(key);
            if (Trade.of(estate) != trade) continue;
            var origin = BlockPos.of(estate.getLongOr("plot", 0));
            double distance = origin.distToCenterSqr(resident.position());
            if (distance >= closest || !new Home(origin, trade.width()).loaded(level)) continue;
            if (readyOnly && !ready(level, estate, trade, resident.blockPosition())) continue;
            closest = distance;
            previous = key;
        }
        if (previous == null) return false;
        String successor = resident.getStringUUID();
        data.merge(estates.getCompoundOrEmpty(previous));
        Blueprint.copyCatalog(estates.getCompoundOrEmpty(previous), data);
        estates.remove(previous);
        houses.put(successor, houses.getCompoundOrEmpty(previous));
        houses.remove(previous);
        if (claims.contains(previous)) {
            claims.putLong(successor, claims.getLongOr(previous, 0));
            claims.remove(previous);
        }
        if (fields.contains(previous)) {
            fields.put(successor, fields.get(previous));
            fields.remove(previous);
        }
        if (data.getIntOr("tier", 0) > 0) {
            for (var chest : HouseSites.allStores(data)) PersonalStorage.inherit(level, chest, previous, successor);
            if (readyOnly) LivingVillages.appoint(resident, trade);
            Workplace.bind(resident, level, data, BlockPos.of(data.getLongOr("bench", 0)));
            Plots.of(level).villages().registerTradeHouse(level, PlotLayout.of(data).origin(), data, resident.getUUID());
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

    private boolean ready(ServerLevel level, CompoundTag estate, Trade trade, BlockPos resident) {
        if (estate.getIntOr("tier", 0) == 0 || !estate.contains("bench")) return false;
        var station = BlockPos.of(estate.getLongOr("bench", 0));
        return level.isLoaded(station) && level.getBlockState(station).is(trade.station())
            && Plots.of(level).villages().serves(estate.getStringOr("village", ""), resident);
    }

    boolean reserveHome(UUID owner, ServerLevel level, Plots plots, Home home) {
        var corner = home.origin();
        var end = corner.offset(home.width() - 1, 0, home.width() - 1);
        if (houses.contains(owner.toString()) || !home.loaded(level)
            || !level.getWorldBorder().isWithinBounds(corner) || !level.getWorldBorder().isWithinBounds(end)
            || intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            || plots.hasHouseIn(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            || plots.villages().roads().intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ())) return false;
        var tag = new CompoundTag();
        tag.putLong("pos", corner.asLong());
        tag.putInt("width", home.width());
        houses.put(owner.toString(), tag);
        changed.run();
        return true;
    }

    List<BlockPos> fields(UUID owner) {
        return Arrays.stream(fields.getLongArray(owner.toString()).orElseGet(() -> new long[0]))
            .mapToObj(BlockPos::of).toList();
    }

    void saveFields(UUID owner, List<BlockPos> corners) {
        fields.putLongArray(owner.toString(), corners.stream().mapToLong(BlockPos::asLong).toArray());
        claims.remove(owner.toString());
        changed.run();
    }

    boolean availableField(UUID owner, ServerLevel level, Plots plots, Home field) {
        var corner = field.origin();
        var end = corner.offset(field.width() - 1, 0, field.width() - 1);
        return field.loaded(level) && level.getWorldBorder().isWithinBounds(corner)
            && level.getWorldBorder().isWithinBounds(end)
            && !intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ(), owner.toString())
            && !plots.hasHouseIn(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            && !plots.villages().roads().intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ());
    }

    private BlockPos origin(String owner) {
        return BlockPos.of(claims.getLongOr(owner, 0));
    }

    BlockPos work(UUID owner) {
        return claims.contains(owner.toString()) ? origin(owner.toString()) : null;
    }

    boolean intersects(int minX, int minZ, int maxX, int maxZ) {
        return intersects(minX, minZ, maxX, maxZ, null);
    }

    private boolean intersects(int minX, int minZ, int maxX, int maxZ, String ignoredClaim) {
        for (String id : claims.keySet()) {
            if (!id.equals(ignoredClaim) && new Home(origin(id), SIZE).overlaps(minX, minZ, maxX, maxZ)) return true;
        }
        for (String id : fields.keySet()) {
            for (long pos : fields.getLongArray(id).orElseThrow()) {
                if (WheatFields.enclosure(BlockPos.of(pos)).overlaps(minX, minZ, maxX, maxZ)) return true;
            }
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

    boolean allowsHarvest(BlockPos pos, UUID clearingOwner) {
        if (clearingOwner == null) return !covers(pos);
        var owner = houseOwner(pos);
        if (owner != null) return owner.equals(clearingOwner);
        return !covers(pos);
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
        if (!availableWork(owner, level, plots, corner)) return false;
        claims.putLong(owner.toString(), corner.asLong());
        changed.run();
        return true;
    }

    boolean availableWork(UUID owner, ServerLevel level, Plots plots, BlockPos corner) {
        if (claims.contains(owner.toString()) || !level.isLoaded(corner)) return false;
        var end = corner.offset(SIZE - 1, 0, SIZE - 1);
        if (!level.getWorldBorder().isWithinBounds(corner) || !level.getWorldBorder().isWithinBounds(end)
            || intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            || plots.hasHouseIn(corner.getX(), corner.getZ(), end.getX(), end.getZ())
            || plots.villages().roads().intersects(corner.getX(), corner.getZ(), end.getX(), end.getZ())) return false;
        return true;
    }
}
