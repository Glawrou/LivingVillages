package dev.livingvillages.village;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.construction.TemporaryStorage;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.diagnostics.ResidentDiagnostics.Severity;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.road.VillageRoads;
import dev.livingvillages.resident.Meetings;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.VillageStock;
import dev.livingvillages.trade.Trade;
import dev.livingvillages.trade.TradeHousing;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/// Реестр деревень измерения. Сохраняется вместе с участками, не требует загрузки чанков.
public final class Villages {
    private final CompoundTag villages;
    private final Runnable changed;
    private final VillageStock stock;
    private final Meetings meetings = new Meetings(this);
    private final VillageRoads roads = new VillageRoads();
    private final Map<String, Long> roadRetry = new HashMap<>();
    private int roadMigrationCursor;

    /// Предоставляет службу встреч жителей.
    /// @return Служба встреч текущего измерения.
    public Meetings meetings() { return meetings; }

    /// Предоставляет индекс запасов деревень.
    /// @return Индекс припасов измерения.
    public VillageStock stock() { return stock; }
    /// Предоставляет реестр дорог деревень.
    /// @return Индекс дорожных секторов измерения.
    public VillageRoads roads() { return roads; }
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

    /// Проверяет, соответствует ли новый участок лесоруба правилам расположения домов.
    /// @param source Положение рабочего места в блоках мира.
    /// @param lot Положение и поворот участка.
    /// @return true, если участок допустим.
    public boolean lumberjackSite(BlockPos source, PlotLayout lot) {
        String id = settlement(source, lot);
        return id == null || densities.get(id).outskirts(PopulationDensity.midpoint(lot.origin()));
    }

    /// Проверяет возможность дорожного подхода к участку лесоруба.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param source Положение рабочего места в блоках мира.
    /// @param lot Положение и поворот участка.
    /// @return true, если участок соответствует требованиям дорожной сети.
    public boolean lumberjackFrontage(ServerLevel level, Plots plots, BlockPos source, PlotLayout lot) {
        var id = settlement(source, lot);
        if (id == null || !hasHouses(id)) return true;
        planNetwork(level, plots, id);
        return roadFrontage(id, lot.roadEntrance());
    }

    /// Связывает выбранный участок лесоруба с существующей или новой деревней.
    /// @param level Серверное измерение.
    /// @param source Положение рабочего места в блоках мира.
    /// @param lot Положение и поворот участка.
    /// @param data Сохраняемое состояние жителя.
    public void assign(ServerLevel level, BlockPos source, PlotLayout lot, CompoundTag data) {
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

    /// Отменяет временные записи, сделанные при выборе участка.
    /// @param data Сохраняемое состояние жителя.
    public void cancelPlan(CompoundTag data) {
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

    /// Проверяет принадлежность позиции области обслуживания деревни.
    /// @param village Идентификатор деревни.
    /// @param position Координаты позиции в мире.
    /// @return true, если деревня обслуживает указанную позицию.
    public boolean serves(String village, BlockPos position) {
        return village.equals(nearest(position));
    }

    /// Ищет деревню для указанной позиции.
    /// @param pos Позиция блока в мире.
    /// @return Идентификатор обслуживающей деревни или null.
    public String nearestVillage(BlockPos pos) { return nearest(pos); }

    /// Читает отношение деревни к игроку.
    /// @param villageId Идентификатор деревни.
    /// @param player Идентификатор игрока.
    /// @return Текущая оценка репутации.
    public VillageReputation.Rating reputation(String villageId, UUID player) {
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

    /// Проверяет наличие зарегистрированных домов в деревне.
    /// @param id Идентификатор записи.
    /// @return true, если в деревне есть дома.
    public boolean hasHouses(String id) { return !houses(id).isEmpty(); }

    /// Проверяет наличие зарегистрированного дома профессии.
    /// @param id Идентификатор записи.
    /// @param trade Профессия ремесленника.
    /// @return true, если дом такой профессии найден.
    public boolean hasTradeHouse(String id, Trade trade) {
        var homes = houses(id);
        return homes.keySet().stream().anyMatch(key -> Trade.of(homes.getCompoundOrEmpty(key)) == trade);
    }

    /// Проверяет, подходит ли позиция для дома ремесленника на окраине деревни.
    /// @param id Идентификатор записи.
    /// @param center Центр области в координатах мира.
    /// @return true, если позиция удовлетворяет правилам окраины.
    public boolean tradeOutskirts(String id, BlockPos center) {
        var density = densities.get(id);
        return density != null && density.outskirts(center) && id.equals(covering(center));
    }

    /// Проверяет достаточность расстояния от дома пшеничника до существующих домов.
    /// @param id Идентификатор записи.
    /// @param site Обследуемый участок.
    /// @return true, если участок проходит проверку расстояния.
    public boolean roomForWheatHouse(String id, TradePlots.Home site) {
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

    /// Ищет ближайший участок лесоруба в указанной деревне.
    /// @param id Идентификатор записи.
    /// @param destination Назначение в блоках мира.
    /// @return Участок или null.
    public PlotLayout nearestLumberjackLot(String id, BlockPos destination) {
        return lumberjackLots(id).stream().min(Comparator.comparingDouble(lot -> lot.origin().distSqr(destination))).orElse(null);
    }

    /// Упорядочивает дорожные сектора деревни по расстоянию.
    /// @param id Идентификатор записи.
    /// @param point Точка отсчёта в блоках мира.
    /// @return Список начал дорожных секторов.
    public List<BlockPos> roadsNear(String id, BlockPos point) {
        return villages.contains(id) ? roads.nearFirst(villages.getCompoundOrEmpty(id), point) : List.of();
    }

    /// Проверяет, примыкает ли выход к подходящему дорожному сектору деревни.
    /// @param id Идентификатор записи.
    /// @param exit Положение выхода в блоках.
    /// @return true, если выход соединён с сетью.
    public boolean roadFrontage(String id, BlockPos exit) {
        return roads.frontage(villages.getCompoundOrEmpty(id), exit);
    }

    /// Проверяет, обслуживает ли позицию какая-либо деревня.
    /// @param pos Позиция блока в мире.
    /// @return true, если найдена обслуживающая деревня.
    public boolean inside(BlockPos pos) {
        return covering(pos) != null;
    }

    /// Ищет полезный маршрут по дороге между двумя точками.
    /// @param from Начальная точка в блоках мира.
    /// @param to Конечная точка в блоках мира.
    /// @return Упакованные центры секторов или пустой массив.
    public long[] roadPath(BlockPos from, BlockPos to) {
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

    /// Планирует или обновляет дорожную сеть выбранной деревни.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param id Идентификатор записи.
    public void planNetwork(ServerLevel level, Plots plots, String id) {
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

    /// Резервирует дорожное ответвление к выходу дома, если рельеф допускает подход.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param id Идентификатор записи.
    /// @param house Запись о доме.
    /// @param exit Положение выхода в блоках.
    /// @return true, если выход уже обслуживается дорогой или ответвление добавлено.
    public boolean connectFront(ServerLevel level, Plots plots, String id, TradePlots.Home house, BlockPos exit) {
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

    /// Связывает ремесленника с деревней около его рабочего места.
    /// @param level Серверное измерение.
    /// @param source Положение рабочего места в блоках мира.
    /// @param data Сохраняемое состояние жителя.
    /// @return Идентификатор выбранной деревни.
    public String joinTrade(ServerLevel level, BlockPos source, CompoundTag data) {
        String id = data.getStringOr("village", "");
        if (villages.contains(id)) return id;
        id = nearest(source);
        if (id == null) id = found(level, source);
        prepareTrade(id, data);
        return id;
    }

    /// Заполняет данные ремесленного хозяйства сведениями деревни.
    /// @param id Идентификатор записи.
    /// @param data Сохраняемое состояние жителя.
    public void prepareTrade(String id, CompoundTag data) {
        var village = villages.getCompoundOrEmpty(id);
        data.putString("village", id);
        data.putString("wood", Wood.of(village).type());
        data.putString("villageColor", flag(id).getStringOr("base", "white"));
        data.putBoolean("masonry", VillageStyle.of(village.getStringOr("biome", "")) == VillageStyle.DESERT);
    }

    /// Выбирает ориентир для поиска участка ближе к окраине деревни.
    /// @param id Идентификатор записи.
    /// @param near Позиция для выбора стороны окраины.
    /// @param distance Расстояние поиска в блоках.
    /// @return Координата ориентира в блоках.
    public BlockPos outskirts(String id, BlockPos near, int distance) {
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

    /// Регистрирует построенный дом ремесленника, его хозяина и запасы.
    /// @param level Серверное измерение.
    /// @param plot Начало жилого участка в блоках.
    /// @param data Сохраняемое состояние жителя.
    /// @param owner Идентификатор владельца.
    public void registerTradeHouse(ServerLevel level, BlockPos plot, CompoundTag data, UUID owner) {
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

    /// Собирает данные деревень для отладочного отображения вокруг игрока.
    /// @param player Позиция игрока в блоках.
    /// @param geometry true для включения геометрии участков и дорог.
    /// @return Снимок данных для передачи клиенту.
    public CompoundTag overview(BlockPos player, boolean geometry) {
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

    /// Выбирает древесину с учётом деревни и местности.
    /// @param level Серверное измерение.
    /// @param source Положение рабочего места в блоках мира.
    /// @param lot Положение и поворот участка.
    /// @return Семейство древесины для нового дома.
    public Wood wood(ServerLevel level, BlockPos source, PlotLayout lot) {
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

    /// Читает данные флага деревни.
    /// @param id Идентификатор записи.
    /// @return Копия характеристик флага или пустая запись.
    public CompoundTag flag(String id) {
        return villages.getCompoundOrEmpty(id).getCompoundOrEmpty("flag").copy();
    }

    /// Обновляет деревню и её индексы по сохранённому участку жителя.
    /// @param level Серверное измерение.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    public void synchronize(ServerLevel level, UUID owner, CompoundTag data) {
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

    /// Освобождает хозяйство в записи деревни.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    public void release(UUID owner, CompoundTag data) {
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

    /// Ищет жильё и записывает назначение для лучника.
    /// @param resident Идентификатор лучника.
    /// @param position Координаты позиции в мире.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если жильё удалось назначить.
    public boolean houseArcher(UUID resident, BlockPos position, CompoundTag data) {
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

    /// Выбирает свободные хозяйства заданной роли.
    /// @param id Идентификатор записи.
    /// @param role Роль жителя или дома.
    /// @return Список свободных домов указанной деревни.
    public List<VillageHouse.Vacancy> vacancies(String id, VillageHouse.Role role) {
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

    /// Проверяет, остаётся ли найденное хозяйство свободным.
    /// @param place Запись о свободном хозяйстве.
    /// @return true, если при проверке владелец не назначен.
    public boolean free(VillageHouse.Vacancy place) {
        return place.equals(new VillageHouse(place.plot(), home(place.plot())).vacancy(place.role()));
    }

    VillageHouse.Vacancy archerVacancy(BlockPos plot, BlockPos station) {
        var place = new VillageHouse(plot, home(plot)).vacancy(VillageHouse.Role.ARCHER);
        return place != null && place.station().equals(station) && !meetings.reserved(place) ? place : null;
    }

    /// Закрепляет свободный дом за новым жителем и переносит данные хозяйства.
    /// @param place Запись о свободном хозяйстве.
    /// @param resident Идентификатор нового хозяина.
    /// @param data Сохраняемое состояние жителя.
    public void settleResident(VillageHouse.Vacancy place, UUID resident, CompoundTag data) {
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

    /// Ищет состояние жителя по дому и роли.
    /// @param plot Начало жилого участка в блоках.
    /// @param role Роль жителя или дома.
    /// @return Копия состояния жителя или пустая запись, если привязки нет.
    public CompoundTag resident(BlockPos plot, VillageHouse.Role role) {
        return home(plot).getCompoundOrEmpty(role.name()).copy();
    }

    /// Связывает роль в доме с сохранённой записью жителя.
    /// @param plot Начало жилого участка в блоках.
    /// @param role Роль жителя или дома.
    /// @param data Сохраняемое состояние жителя.
    public void bind(BlockPos plot, VillageHouse.Role role, CompoundTag data) {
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
