package dev.livingvillages.village;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.resident.Workplace;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.trade.Trade;
import dev.livingvillages.trade.TradeOrders;
import dev.livingvillages.trade.WheatFields;
import dev.livingvillages.workstation.Workstations;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/// Хранит рабочие чанки новых профессий отдельно от участков домов.
public final class TradePlots {
    /// Ширина и длина ремесленного участка в блоках.
    public static final int SIZE = 16;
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

    /// Жилой участок шахтёра или пшеничника и параметры его дома.
    /// @param origin Начало дома по минимальным X и Z.
    /// @param width Длина стороны участка в блоках.
    public record Home(BlockPos origin, int width) {
        /// Проверяет пересечение контура дома с указанной областью.
        /// @param minX Минимальная координата X включительно, в блоках.
        /// @param minZ Минимальная координата Z включительно, в блоках.
        /// @param maxX Максимальная координата X включительно, в блоках.
        /// @param maxZ Максимальная координата Z включительно, в блоках.
        /// @return true, если области имеют общую клетку.
        public boolean overlaps(int minX, int minZ, int maxX, int maxZ) {
            return origin.getX() <= maxX && origin.getX() + width - 1 >= minX
                && origin.getZ() <= maxZ && origin.getZ() + width - 1 >= minZ;
        }

        /// Проверяет, загружены ли все чанки, занятые домом.
        /// @param level Серверное измерение.
        /// @return true для полностью загруженного участка.
        public boolean loaded(ServerLevel level) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + width - 1) >> 4; z++) {
                for (int x = origin.getX() >> 4; x <= (origin.getX() + width - 1) >> 4; x++) {
                    if (level.getChunkSource().getChunkNow(x, z) == null) return false;
                }
            }
            return true;
        }
    }

    /// Читает запись о доме владельца.
    /// @param owner Идентификатор владельца.
    /// @return Границы дома или null при отсутствии записи.
    public Home home(UUID owner) {
        var tag = houses.getCompoundOrEmpty(owner.toString());
        return tag.contains("pos") ? new Home(BlockPos.of(tag.getLongOr("pos", 0)), tag.getIntOr("width", 9)) : null;
    }

    /// Зарезервированный проект нового дома или расширения ремесленного участка.
    /// @param id Идентификатор проекта.
    /// @param data Сохраняемая запись владельца и проекта.
    public record Project(UUID id, CompoundTag data) {
        /// Читает фазу, позицию и материалы проекта из его состояния.
        /// @return Сохранённое состояние работ по проекту.
        public CompoundTag work() { return data.getCompoundOrEmpty("tradeProject"); }
    }

    /// Ищет отдельный проект ремесленника.
    /// @param id Идентификатор записи.
    /// @return Проект или null при отсутствии записи.
    public Project project(String id) {
        return projects.contains(id) ? new Project(UUID.fromString(id), projects.getCompoundOrEmpty(id)) : null;
    }

    /// Выбирает проекты, связанные с деревней.
    /// @param village Идентификатор деревни.
    /// @return Список проектов деревни.
    public List<Project> projects(String village) {
        return projects.keySet().stream().map(this::project)
            .filter(project -> village.equals(project.data().getStringOr("village", ""))).toList();
    }

    /// Отменяет ещё не начатый проект дома пшеничника при допустимом состоянии площадки и работ.
    /// @param order Кандидат на удаление из реестра проектов.
    /// @param now Текущее время мира в игровых тактах.
    /// @return true, если проект удалён.
    public boolean discardUnstartedWheat(Project order, long now) {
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

    /// Добавляет проект ремесленника в реестр сохранения.
    /// @param id Идентификатор записи.
    /// @param data Сохраняемое состояние жителя.
    public void startProject(UUID id, CompoundTag data) {
        projects.put(id.toString(), data);
        changed.run();
    }

    /// Добавляет задания по замене старых рабочих блоков в свободных хозяйствах деревни.
    /// @param village Идентификатор деревни.
    public void queueLegacyStations(String village) {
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

    /// Обновляет запись проекта и снимает её после завершения.
    /// @param project Изменённая запись проекта.
    /// @param complete true, если работы завершены и запись можно удалить.
    public void saveProject(Project project, boolean complete) {
        if (complete) {
            projects.remove(project.id().toString());
            project.data().remove("tradeProject");
            vacate(project.id(), project.data());
        }
        changed.run();
    }

    /// Сохраняет свободное хозяйство ремесленника для наследования и освобождает его владельца.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    public void vacate(UUID owner, CompoundTag data) {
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

    /// Назначает ремесленнику свободный участок подходящего хозяйства.
    /// @param level Серверное измерение.
    /// @param resident Житель, участвующий в операции.
    /// @param data Сохраняемое состояние жителя.
    /// @param trade Профессия ремесленника.
    /// @return true, если участок унаследован.
    public boolean inherit(ServerLevel level, net.minecraft.world.entity.npc.villager.Villager resident, CompoundTag data, Trade trade) {
        return inherit(level, resident, data, trade, false);
    }

    /// Ищет для нового ремесленника готовое хозяйство с подходящим рабочим местом.
    /// @param level Серверное измерение.
    /// @param resident Житель, участвующий в операции.
    /// @param data Сохраняемое состояние жителя.
    /// @param trade Профессия ремесленника.
    /// @return true, если хозяйство назначено.
    public boolean claimReady(ServerLevel level, net.minecraft.world.entity.npc.villager.Villager resident, CompoundTag data, Trade trade) {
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

    /// Закрепляет жилой участок после проверки загрузки и конфликтов застройки.
    /// @param owner Идентификатор будущего хозяина.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param home Предлагаемый участок дома.
    /// @return true, если участок закреплён.
    public boolean reserveHome(UUID owner, ServerLevel level, Plots plots, Home home) {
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

    /// Читает начала закреплённых полей.
    /// @param owner Идентификатор владельца.
    /// @return Список координат полей в блоках.
    public List<BlockPos> fields(UUID owner) {
        return Arrays.stream(fields.getLongArray(owner.toString()).orElseGet(() -> new long[0]))
            .mapToObj(BlockPos::of).toList();
    }

    /// Сохраняет новые поля и освобождает прежнюю рабочую заявку.
    /// @param owner Идентификатор владельца.
    /// @param corners Начала полей в блоках мира.
    public void saveFields(UUID owner, List<BlockPos> corners) {
        fields.putLongArray(owner.toString(), corners.stream().mapToLong(BlockPos::asLong).toArray());
        claims.remove(owner.toString());
        changed.run();
    }

    /// Проверяет, можно ли закрепить выделенную область под поле.
    /// @param owner Идентификатор владельца.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param field Границы предлагаемого поля.
    /// @return true, если область загружена и доступна для поля.
    public boolean availableField(UUID owner, ServerLevel level, Plots plots, Home field) {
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

    /// Читает начало закреплённого рабочего участка ремесленника.
    /// @param owner Идентификатор владельца.
    /// @return Координата рабочего участка или null.
    public BlockPos work(UUID owner) {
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

    /// Ищет владельца дома по координатам внутри участка.
    /// @param pos Позиция блока в мире.
    /// @return Идентификатор владельца или null.
    public UUID houseOwner(BlockPos pos) {
        for (String id : houses.keySet()) {
            var tag = houses.getCompoundOrEmpty(id);
            var home = new Home(BlockPos.of(tag.getLongOr("pos", 0)), tag.getIntOr("width", 9));
            if (home.overlaps(pos.getX(), pos.getZ(), pos.getX(), pos.getZ())) return UUID.fromString(id);
        }
        return null;
    }

    /// Закрепляет рабочий участок ремесленника.
    /// @param owner Идентификатор владельца.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param corner Начало рабочего участка в блоках.
    /// @return true, если участок доступен и закреплён.
    public boolean reserve(UUID owner, ServerLevel level, Plots plots, BlockPos corner) {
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
