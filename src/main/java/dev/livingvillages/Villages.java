package dev.livingvillages;

import dev.livingvillages.ResidentDiagnostics.Severity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.*;

/** Реестр деревень измерения. Сохраняется вместе с участками, не требует загрузки чанков. */
final class Villages {
    private final CompoundTag villages;
    private final Runnable changed;
    private final VillageStock stock;
    private final Meetings meetings = new Meetings(this);
    private final VillageRoads roads = new VillageRoads();
    private final Map<String, Long> roadRetry = new HashMap<>();
    private int roadMigrationCursor;

    Meetings meetings() { return meetings; }

    VillageStock stock() { return stock; }
    VillageRoads roads() { return roads; }
    private final Map<BlockPos, String> membership = new HashMap<>();
    private final Map<String, PopulationDensity> densities = new TreeMap<>();

    void restoreCenters(ServerLevel level) {
        for (String id : villages.keySet()) {
            var village = villages.getCompoundOrEmpty(id);
            var keys = houses(id).keySet();
            if (!village.contains("center")) {
                if (keys.isEmpty()) continue;
                var first = BlockPos.of(keys.stream().mapToLong(Long::parseLong).min().orElseThrow());
                village.putLong("center", VillageCenter.choose(level, first).asLong());
                changed.run();
            }
            var density = new PopulationDensity(BlockPos.of(village.getLongOr("center", 0)));
            for (String key : keys) density.add(BlockPos.of(Long.parseLong(key)), width(houses(id).getCompoundOrEmpty(key)));
            densities.put(id, density);
        }
    }

    private String covering(BlockPos pos) {
        int highest = 0;
        String best = null;
        for (var entry : densities.entrySet()) {
            int value = entry.getValue().at(pos.getX(), pos.getZ());
            if (value > highest) {
                highest = value;
                best = entry.getKey();
            }
        }
        return best;
    }

    private String settlement(BlockPos source, PlotLayout lot) {
        String id = covering(PopulationDensity.midpoint(lot.origin()));
        if (id == null) id = covering(source);
        return id == null ? nearest(lot.origin()) : id;
    }

    boolean lumberjackSite(BlockPos source, PlotLayout lot) {
        String id = settlement(source, lot);
        return id == null || densities.get(id).outskirts(PopulationDensity.midpoint(lot.origin()));
    }

    boolean lumberjackFrontage(ServerLevel level, Plots plots, BlockPos source, PlotLayout lot) {
        var id = settlement(source, lot);
        if (id == null || !hasHouses(id)) return true;
        planNetwork(level, plots, id);
        return roadFrontage(id, lot.roadEntrance());
    }

    void assign(ServerLevel level, BlockPos source, PlotLayout lot, CompoundTag data) {
        String id = settlement(source, lot);
        if (id == null) id = found(level, lot.origin());
        var village = villages.getCompoundOrEmpty(id);
        if (!village.contains("plans")) village.put("plans", new CompoundTag());
        village.getCompoundOrEmpty("plans").putBoolean(Long.toString(lot.origin().asLong()), true);
        data.putString("village", id);
        data.putString("wood", Wood.of(village).type());
        changed.run();
        log(level, Severity.INFO, "plot_reserved", id, lot.origin(), "");
    }

    void cancelPlan(CompoundTag data) {
        String id = data.getStringOr("village", "");
        var plans = villages.getCompoundOrEmpty(id).getCompoundOrEmpty("plans");
        plans.remove(Long.toString(PlotLayout.of(data).origin().asLong()));
        if (plans.keySet().isEmpty() && houses(id).keySet().isEmpty()) {
            villages.remove(id);
            densities.remove(id);
            pending.clear();
        }
        data.remove("village");
        data.remove("villageColor");
        changed.run();
    }
    private final Map<BlockPos, Optional<String>> pending = new HashMap<>();
    private final Map<Territory, List<BlockPos>> neighborhoods = new HashMap<>();

    Villages(CompoundTag villages, Runnable changed) {
        this.villages = villages;
        this.changed = changed;
        stock = new VillageStock(changed);
        for (String id : villages.keySet()) {
            roads.index(villages.getCompoundOrEmpty(id).getCompoundOrEmpty("roadSectors"));
            for (String key : houses(id).keySet()) {
                var plot = BlockPos.of(Long.parseLong(key));
                var home = houses(id).getCompoundOrEmpty(key);
                index(plot, id);
                if (new VillageHouse(plot, home).alignSavedBeds()) changed.run();
                stock.register(id, home);
            }
        }
    }

    private CompoundTag houses(String id) {
        return villages.getCompoundOrEmpty(id).getCompoundOrEmpty("houses");
    }

    private void index(BlockPos plot, String id) {
        pending.clear();
        membership.put(plot, id);
        if (densities.containsKey(id)) densities.get(id).add(plot, width(home(plot)));
        neighborhoods.computeIfAbsent(Territory.around(plot), ignored -> new ArrayList<>()).add(plot);
    }

    boolean serves(String village, BlockPos position) {
        return village.equals(nearest(position));
    }

    String nearestVillage(BlockPos pos) { return nearest(pos); }

    VillageReputation.Rating reputation(String villageId, UUID player) {
        return villages.getCompound(villageId).map(village -> VillageReputation.read(village, player)).orElse(null);
    }

    boolean setReputation(ServerLevel level, String villageId, UUID player, VillageReputation.Rating rating) {
        var village = villages.getCompound(villageId).orElse(null);
        if (village == null) return false;
        var previous = VillageReputation.read(village, player);
        if (VillageReputation.write(village, player, rating)) {
            changed.run();
            log(level, Severity.INFO, "reputation_changed", villageId, null,
                "player=" + player + " | old_score=" + previous.score() + " | score=" + rating.score());
        }
        return true;
    }

    String name(String villageId) { return villages.getCompoundOrEmpty(villageId).getCompoundOrEmpty("flag").getStringOr("name", villageId); }

    private void log(ServerLevel level, Severity severity, String event, String id, BlockPos pos, String detail) {
        if (ResidentDiagnostics.enabled(level)) ResidentDiagnostics.village(level, severity, event, id, name(id), pos, detail);
    }

    boolean hasHouses(String id) { return !houses(id).isEmpty(); }

    boolean hasTradeHouse(String id, Trade trade) {
        var homes = houses(id);
        return homes.keySet().stream().anyMatch(key -> Trade.of(homes.getCompoundOrEmpty(key)) == trade);
    }

    boolean tradeOutskirts(String id, BlockPos center) {
        var density = densities.get(id);
        return density != null && density.outskirts(center) && id.equals(covering(center));
    }

    boolean roomForWheatHouse(String id, TradePlots.Home site) {
        var origin = site.origin();
        int margin = 10;
        int span = site.width() - 1;
        var homes = houses(id);
        for (var key : homes.keySet()) {
            if (!homes.getCompoundOrEmpty(key).contains(VillageHouse.Role.LUMBERJACK.name())) continue;
            var neighbor = new TradePlots.Home(BlockPos.of(Long.parseLong(key)), PlotLayout.SIZE);
            if (neighbor.overlaps(origin.getX() - margin, origin.getZ() - margin,
                    origin.getX() + span + margin, origin.getZ() + span + margin)) return false;
        }
        return true;
    }

    private List<PlotLayout> lumberjackLots(String id) {
        var homes = houses(id);
        return homes.keySet().stream().filter(key -> homes.getCompoundOrEmpty(key).contains(VillageHouse.Role.LUMBERJACK.name()))
            .map(key -> new PlotLayout(BlockPos.of(Long.parseLong(key)), homes.getCompoundOrEmpty(key).getIntOr("rotation", 0)))
            .toList();
    }

    PlotLayout nearestLumberjackLot(String id, BlockPos destination) {
        return lumberjackLots(id).stream().min(Comparator.comparingDouble(lot -> lot.origin().distSqr(destination))).orElse(null);
    }

    List<BlockPos> roadsNear(String id, BlockPos point) {
        return villages.contains(id) ? roads.nearFirst(villages.getCompoundOrEmpty(id), point) : List.of();
    }

    boolean roadFrontage(String id, BlockPos exit) {
        return roads.frontage(villages.getCompoundOrEmpty(id), exit);
    }

    boolean inside(BlockPos pos) {
        return covering(pos) != null;
    }

    long[] roadPath(BlockPos from, BlockPos to) {
        var id = covering(from);
        if (id == null) id = nearestVillage(from);
        if (id == null) return new long[0];
        return roads.path(villages.getCompoundOrEmpty(id), from, to, changed);
    }

    private BlockPos frontage(BlockPos origin, CompoundTag house) {
        var trade = Trade.of(house);
        if (trade != null) {
            var plan = Blueprint.current(house);
            return TradeHousing.frontExit(new TradePlots.Home(origin, trade.width()), plan);
        }
        return new PlotLayout(origin, house.getIntOr("rotation", 0)).roadEntrance();
    }

    void planNetwork(ServerLevel level, Plots plots, String id) {
        var village = villages.getCompoundOrEmpty(id);
        boolean existing = village.getCompoundOrEmpty("roadSectors").contains("network");
        if (existing && village.getBooleanOr("frontageRoads", false)) return;
        long now = level.getGameTime();
        if (now < roadRetry.getOrDefault(id, 0L)) return;
        var density = densities.get(id);
        if (density == null) return;
        var homes = houses(id);
        var source = homes.keySet().stream().mapToLong(Long::parseLong).mapToObj(BlockPos::of)
            .min(Comparator.comparingInt((BlockPos pos) -> Trade.of(home(pos)) == null ? 0 : 1)
                .thenComparingDouble(density.center()::distSqr).thenComparingLong(BlockPos::asLong)).orElse(null);
        if (source == null) return;
        var house = home(source);
        boolean lumberjack = Trade.of(house) == null;
        if (existing && !lumberjack) return;
        var entrance = frontage(source, house);
        if (!level.isLoaded(entrance)) return;
        roadRetry.put(id, now + 100);
        boolean planned = lumberjack
            ? roads.planFrontage(level, plots, village, entrance, density.center(), lumberjackLots(id))
            : roads.plan(level, plots, village, entrance, density.center());
        if (!planned) {
            log(level, Severity.WARNING, "road_plan_blocked", id, entrance, "");
            return;
        }
        roadRetry.remove(id);
        changed.run();
        log(level, Severity.INFO, "road_network_planned", id, entrance, "");
    }

    void replanOldRoads(ServerLevel level, Plots plots) {
        var pending = new ArrayList<Map.Entry<String, BlockPos>>();
        for (var id : villages.keySet()) {
            var homes = houses(id);
            for (var key : homes.keySet()) {
                var origin = BlockPos.of(Long.parseLong(key));
                if (level.isLoaded(origin)) pending.add(Map.entry(id, origin));
            }
        }
        if (pending.isEmpty()) return;
        var entry = pending.get(Math.floorMod(roadMigrationCursor++, pending.size()));
        var id = entry.getKey();
        var origin = entry.getValue();
        var home = home(origin);
        planNetwork(level, plots, id);
        connectFront(level, plots, id, new TradePlots.Home(origin, width(home)), frontage(origin, home));
    }

    boolean connectFront(ServerLevel level, Plots plots, String id, TradePlots.Home house, BlockPos exit) {
        if (roadFrontage(id, exit)) return true;
        if (!house.loaded(level) || !level.isLoaded(exit)) return false;
        var village = villages.getCompoundOrEmpty(id);
        boolean connected;
        if (!hasHouses(id) && roads.corners(village).isEmpty()) {
            var density = densities.get(id);
            connected = density != null && roads.plan(level, plots, village, exit, density.center());
        } else connected = roads.attach(level, plots, village, house, exit, lumberjackLots(id));
        if (connected) changed.run();
        log(level, connected ? Severity.INFO : Severity.WARNING, connected ? "road_front_connected" : "road_front_blocked", id, exit, "");
        return connected;
    }

    private static int width(CompoundTag house) {
        var trade = Trade.of(house);
        return trade == null ? PlotLayout.SIZE : trade.width();
    }

    String joinTrade(ServerLevel level, BlockPos source, CompoundTag data) {
        String id = data.getStringOr("village", "");
        if (villages.contains(id)) return id;
        id = nearest(source);
        if (id == null) id = found(level, source);
        prepareTrade(id, data);
        return id;
    }

    void prepareTrade(String id, CompoundTag data) {
        var village = villages.getCompoundOrEmpty(id);
        data.putString("village", id);
        data.putString("wood", Wood.of(village).type());
        data.putString("villageColor", flag(id).getStringOr("base", "white"));
        data.putBoolean("masonry", VillageStyle.of(village.getStringOr("biome", "")) == VillageStyle.DESERT);
    }

    BlockPos outskirts(String id, BlockPos near, int distance) {
        var density = densities.get(id);
        if (density == null) return near;
        var center = density.center();
        var direction = houses(id).keySet().stream().mapToLong(Long::parseLong).mapToObj(BlockPos::of)
            .filter(pos -> home(pos).contains(VillageHouse.Role.LUMBERJACK.name()))
            .max(Comparator.comparingDouble(center::distSqr)).orElse(near);
        int dx = direction.getX() - center.getX();
        int dz = direction.getZ() - center.getZ();
        if (dx == 0 && dz == 0) dx = 1;
        int spread = (int)Math.ceil(Math.hypot(dx, dz));
        int radius = spread + distance;
        return new BlockPos(center.getX() + dx * radius / spread, near.getY(), center.getZ() + dz * radius / spread);
    }

    void registerTradeHouse(ServerLevel level, BlockPos plot, CompoundTag data, UUID owner) {
        String id = data.getStringOr("village", "");
        if (!villages.contains(id)) return;
        var homes = houses(id);
        String key = Long.toString(plot.asLong());
        if (!homes.contains(key)) {
            var entry = new CompoundTag();
            entry.putString("trade", data.getStringOr("trade", ""));
            homes.put(key, entry);
            index(plot, id);
        }
        var tag = homes.getCompoundOrEmpty(key);
        int tier = data.getIntOr("tier", 1);
        boolean updated = tag.getIntOr("tier", 0) != tier || !tag.getStringOr("owner", "").equals(owner == null ? "" : owner.toString());
        tag.putInt("tier", tier);
        tag.putInt("rotation", data.getIntOr("rotation", 0));
        Blueprint.copyCatalog(data, tag);
        tag.putString("trade", data.getStringOr("trade", ""));
        if (owner == null) tag.remove("owner");
        else tag.putString("owner", owner.toString());
        tag.putLong("station", data.getLongOr("bench", 0));
        stock.relocate(id, tag, new LinkedHashSet<>(HouseSites.allStores(data)));
        if (updated) log(level, Severity.INFO, "trade_house_registered", id, plot,
            "tier=" + tier + " | trade=" + data.getStringOr("trade", "") + " | owner=" + (owner == null ? "none" : owner));
    }

    CompoundTag overview(BlockPos player, boolean geometry) {
        var tag = new CompoundTag();
        var area = Territory.around(player);
        BlockPos closest = null;
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                var cell = new Territory(area.x() + dx, area.z() + dz);
                for (var home : neighborhoods.getOrDefault(cell, List.of())) {
                    if (closest == null || home.distSqr(player) < closest.distSqr(player)) closest = home;
                }
            }
        }
        String id = covering(player);
        if (id == null && closest != null) id = membership.get(closest);
        if (id == null) return tag;
        tag.putString("name", flag(id).getStringOr("name", ""));
        if (geometry) {
            tag.putLong("center", densities.get(id).center().asLong());
            var homes = houses(id);
            long[] lots = new long[homes.keySet().size() * 4];
            int i = 0;
            for (String key : homes.keySet()) {
                var home = homes.getCompoundOrEmpty(key);
                lots[i++] = Long.parseLong(key);
                lots[i++] = home.getIntOr("rotation", 0);
                lots[i++] = width(home);
                lots[i++] = home.contains(VillageHouse.Role.LUMBERJACK.name()) ? 1 : 0;
            }
            tag.putLongArray("lots", lots);
            tag.putLongArray("roadSectors", VillageRoads.sectors(villages.getCompoundOrEmpty(id).getCompoundOrEmpty("roadSectors")));
        }
        return tag;
    }

    private String nearest(BlockPos plot) {
        var area = Territory.around(plot);
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        for (int dx = -32; dx <= 32; dx += 16) {
            for (int dz = -32; dz <= 32; dz += 16) {
                var cell = new Territory(area.x() + dx, area.z() + dz);
                for (var home : neighborhoods.getOrDefault(cell, List.of())) {
                    double d = home.distSqr(plot);
                    if (d < distance || d == distance && home.asLong() < best.asLong()) {
                        best = home;
                        distance = d;
                    }
                }
            }
        }
        return best == null ? covering(plot) : membership.get(best);
    }

    Wood wood(ServerLevel level, BlockPos source, PlotLayout lot) {
        String id = settlement(source, lot);
        return id == null ? new Wood(Wood.forBiome(level.getBiome(lot.origin()).getRegisteredName()))
            : Wood.of(villages.getCompoundOrEmpty(id));
    }

    private String found(ServerLevel level, BlockPos plot) {
        String id = UUID.randomUUID().toString();
        String biome = level.getBiome(plot).getRegisteredName();
        var village = new CompoundTag();
        village.putString("biome", biome);
        village.putString("wood", Wood.forBiome(biome));
        village.put("flag", flag(level, biome));
        village.put("houses", new CompoundTag());
        var center = VillageCenter.choose(level, plot);
        village.putLong("center", center.asLong());
        densities.put(id, new PopulationDensity(center));
        pending.clear();
        villages.put(id, village);
        changed.run();
        log(level, Severity.INFO, "village_founded", id, center, "biome=" + biome);
        return id;
    }

    private static CompoundTag flag(ServerLevel level, String biome) {
        var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN).keySet().stream()
            .filter(key -> key.getNamespace().equals("minecraft") && !key.getPath().equals("base"))
            .map(key -> key.getPath()).sorted().toList();
        return VillageStyle.of(biome).generate(level.getRandom(), patterns);
    }

    CompoundTag flag(String id) {
        return villages.getCompoundOrEmpty(id).getCompoundOrEmpty("flag").copy();
    }

    void synchronize(ServerLevel level, UUID owner, CompoundTag data) {
        if (!data.contains("plot")) return;
        var plot = PlotLayout.of(data).origin();
        int tier = data.getIntOr("tier", 0);
        String id = membership.get(plot);
        if (id == null) {
            id = data.getStringOr("village", "");
            if (!densities.containsKey(id))
                id = pending.computeIfAbsent(plot, pos -> Optional.ofNullable(nearest(pos))).orElse(null);
            if (id == null && tier == 0) return;
            if (id == null && !level.isLoaded(plot)) return;
            if (id == null) id = found(level, plot);
            if (tier > 0) {
                villages.getCompoundOrEmpty(id).getCompoundOrEmpty("plans").remove(Long.toString(plot.asLong()));
                houses(id).put(Long.toString(plot.asLong()), new CompoundTag());
                index(plot, id);
            }
        }
        var village = villages.getCompoundOrEmpty(id);
        if (!village.contains("flag")) {
            village.put("flag", flag(level, village.getStringOr("biome", "")));
            changed.run();
        }
        String type = Wood.of(village).type();
        if (!type.equals(Wood.of(data).type())) {
            data.putString("wood", type);
            data.remove("inspect");
        }
        if (!id.equals(data.getStringOr("village", ""))) data.putString("village", id);
        if (!data.contains("villageColor")) data.putString("villageColor", village.getCompoundOrEmpty("flag").getStringOr("base", "white"));
        if (tier == 0) return;
        var home = houses(id).getCompoundOrEmpty(Long.toString(plot.asLong()));
        boolean sameTier = home.getIntOr("tier", 0) == tier;
        int temporary = TemporaryStorage.count(data);
        if (!sameTier || !home.contains("stores") || home.getIntOr("temporary", -1) != temporary) {
            var positions = new LinkedHashSet<>(HouseSites.allStores(data));
            for (int i = 0; i < temporary; i++) positions.add(TemporaryStorage.position(data, i));
            home.putInt("temporary", temporary);
            stock.relocate(id, home, positions);
        }
        boolean shared = home.getCompoundOrEmpty(VillageHouse.Role.ARCHER.name()).contains("resident");
        if (!data.contains("moving") && shared != data.getBooleanOr("splitStores", false))
            data.putBoolean("splitStores", shared);
        var current = home.getCompoundOrEmpty(VillageHouse.Role.LUMBERJACK.name());
        if (sameTier && owner.toString().equals(current.getStringOr("resident", ""))) {
            if (current.contains("bed") && current.getLongOr("bed", 0) != data.getLongOr("assignedBed", Long.MIN_VALUE))
                data.putLong("assignedBed", current.getLongOr("bed", 0));
            return;
        }
        new VillageHouse(plot, home).update(Blueprint.current(data), data.getIntOr("rotation", 0), owner);
        var seat = home.getCompoundOrEmpty(VillageHouse.Role.LUMBERJACK.name());
        if (seat.contains("bed")) data.putLong("assignedBed", seat.getLongOr("bed", 0));
        changed.run();
        log(level, Severity.INFO, "lumberjack_house_registered", id, plot, "tier=" + tier + " | owner=" + owner);
    }

    void release(UUID owner, CompoundTag data) {
        if (!data.contains("plot")) return;
        var plot = PlotLayout.of(data).origin();
        String id = membership.get(plot);
        if (id == null) return;
        new VillageHouse(plot, houses(id).getCompoundOrEmpty(Long.toString(plot.asLong()))).release(owner);
        changed.run();
    }

    private int nextShift(String id) {
        int[] assigned = new int[3];
        var homes = houses(id);
        for (String key : homes.keySet()) {
            var seat = homes.getCompoundOrEmpty(key).getCompoundOrEmpty(VillageHouse.Role.ARCHER.name());
            int shift = seat.getIntOr("shift", -1);
            if (seat.contains("resident") && shift >= 0 && shift < assigned.length) assigned[shift]++;
        }
        int next = 0;
        for (int i = 1; i < assigned.length; i++) {
            if (assigned[i] < assigned[next]) next = i;
        }
        return next;
    }

    boolean houseArcher(UUID resident, BlockPos position, CompoundTag data) {
        var plot = data.contains("plot") ? PlotLayout.of(data).origin() : null;
        String id = plot == null ? nearest(position) : membership.get(plot);
        if (id == null) return false;
        if (plot == null) {
            var vacancy = vacancies(id, VillageHouse.Role.ARCHER).stream().filter(v -> !meetings.reserved(v))
                .min(Comparator.comparingDouble(v -> v.bed().distSqr(position))).orElse(null);
            if (vacancy == null) return false;
            plot = vacancy.plot();
        }
        var house = houses(id).getCompoundOrEmpty(Long.toString(plot.asLong()));
        var seat = house.getCompoundOrEmpty(VillageHouse.Role.ARCHER.name());
        if (!seat.contains("station") || !seat.contains("bed")) return false;
        if (seat.contains("resident") && !resident.toString().equals(seat.getStringOr("resident", ""))) return false;
        if (!seat.contains("resident") || !seat.contains("shift")) {
            seat.putInt("shift", nextShift(id));
            seat.putString("resident", resident.toString());
            changed.run();
        }
        bind(plot, VillageHouse.Role.ARCHER, data);
        if (data.contains("first") && !seat.contains("first")) rememberName(seat, data);
        data.putInt("shift", seat.getIntOr("shift", 0));
        return true;
    }

    List<VillageHouse.Vacancy> vacancies(String id, VillageHouse.Role role) {
        var result = new ArrayList<VillageHouse.Vacancy>();
        var houses = houses(id);
        for (String key : houses.keySet()) {
            var plot = BlockPos.of(Long.parseLong(key));
            var vacancy = new VillageHouse(plot, houses.getCompoundOrEmpty(key)).vacancy(role);
            if (vacancy != null) result.add(vacancy);
        }
        return List.copyOf(result);
    }

    private CompoundTag home(BlockPos plot) {
        String id = membership.get(plot);
        return id == null ? new CompoundTag() : houses(id).getCompoundOrEmpty(Long.toString(plot.asLong()));
    }

    boolean isWorkstation(BlockPos plot, long pos) {
        var seat = home(plot).getCompoundOrEmpty(VillageHouse.Role.LUMBERJACK.name());
        return seat.contains("station") && seat.getLongOr("station", 0) == pos;
    }

    boolean hasLumberjack(BlockPos plot, UUID other) {
        var seat = home(plot).getCompoundOrEmpty(VillageHouse.Role.LUMBERJACK.name());
        return seat.contains("resident") && !other.toString().equals(seat.getStringOr("resident", ""));
    }

    boolean canInherit(BlockPos plot, UUID heir) {
        var house = home(plot);
        var role = VillageHouse.Role.LUMBERJACK;
        var vacancy = new VillageHouse(plot, house).vacancy(role);
        if (vacancy != null && meetings.reserved(vacancy)) return false;
        return !hasLumberjack(plot, heir);
    }

    boolean free(VillageHouse.Vacancy place) {
        return place.equals(new VillageHouse(place.plot(), home(place.plot())).vacancy(place.role()));
    }

    VillageHouse.Vacancy archerVacancy(BlockPos plot, BlockPos station) {
        var place = new VillageHouse(plot, home(plot)).vacancy(VillageHouse.Role.ARCHER);
        return place != null && place.station().equals(station) && !meetings.reserved(place) ? place : null;
    }

    void settleResident(VillageHouse.Vacancy place, UUID resident, CompoundTag data) {
        var house = home(place.plot());
        var seat = house.getCompoundOrEmpty(place.role().name());
        seat.putString("resident", resident.toString());
        seat.remove("shift");
        rememberName(seat, data);
        bind(place.plot(), place.role(), data);
        changed.run();
    }

    private void rememberName(CompoundTag seat, CompoundTag data) {
        seat.putInt("first", data.getIntOr("first", 0));
        seat.putInt("last", data.getIntOr("last", 0));
        changed.run();
    }

    CompoundTag resident(BlockPos plot, VillageHouse.Role role) {
        return home(plot).getCompoundOrEmpty(role.name()).copy();
    }

    void bind(BlockPos plot, VillageHouse.Role role, CompoundTag data) {
        String id = membership.get(plot);
        if (id == null) return;
        var house = home(plot);
        var seat = house.getCompoundOrEmpty(role.name());
        if (!seat.contains("bed") || !seat.contains("station")) return;
        data.putString("village", id);
        data.putString("villageColor", villages.getCompoundOrEmpty(id).getCompoundOrEmpty("flag").getStringOr("base", "white"));
        data.putBoolean("archerStores", role == VillageHouse.Role.ARCHER);
        data.putBoolean("splitStores", house.getCompoundOrEmpty(VillageHouse.Role.ARCHER.name()).contains("resident"));
        data.putString("wood", Wood.of(villages.getCompoundOrEmpty(id)).type());
        data.putLong("plot", plot.asLong());
        data.putInt("rotation", house.getIntOr("rotation", 0));
        data.putInt("tier", house.getIntOr("tier", 0));
        Blueprint.copyCatalog(house, data);
        data.putLong("assignedBed", seat.getLongOr("bed", 0));
        data.putLong("bench", seat.getLongOr("station", 0));
    }
}
