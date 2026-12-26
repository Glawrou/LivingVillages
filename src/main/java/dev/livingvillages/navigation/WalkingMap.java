package dev.livingvillages.navigation;

import static dev.livingvillages.navigation.WalkingTile.EMPTY;
import static dev.livingvillages.navigation.WalkingTile.HAZARD;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.ConstructionSite;
import dev.livingvillages.navigation.road.VillageRoads;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.village.Plots;
import dev.livingvillages.workstation.WorkstationBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

/// Хранит поверхности, обследованные работниками измерения, и оценивает опасность шагов.
@EventBusSubscriber(modid = "livingvillages")
public final class WalkingMap extends SavedData {
    private static final int FORMAT = 2;
    private static final SavedDataType<WalkingMap> TYPE = new SavedDataType<>(
        Identifier.parse("livingvillages:walking_map"), WalkingMap::new,
        CompoundTag.CODEC.xmap(WalkingMap::read, WalkingMap::snapshot));
    private static final Map<ServerLevel, WalkingMap> ACTIVE = new WeakHashMap<>();
    private static final int LIMIT = 1024;
    private static final int HALF = 4;
    private static final int HEIGHT = 3;
    private static final int SAFE_DROP = 2;
    private static final float HAZARD_COST = 10f;
    private final Long2ObjectOpenHashMap<HousePassage> homes = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<List<HousePassage>> zones = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<WalkingTile> tiles = new Long2ObjectLinkedOpenHashMap<>();
    private final Map<Villager, Window> observers = new WeakHashMap<>();
    private CompoundTag restoredHomes;
    private VillageRoads roads;
    private long revision;
    private long edits;

    // При подключении измерения регистрируем карту до первых изменений блоков и тиков жителей.
    @SubscribeEvent
    static void loadLevel(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) Plots.of(level);
    }

    /// Загружает карту измерения или создаёт новую, затем регистрирует её для поиска.
    /// @param level Серверное измерение.
    /// @return Активная карта этого измерения.
    public static WalkingMap attach(ServerLevel level) {
        var map = level.getDataStorage().computeIfAbsent(TYPE);
        ACTIVE.put(level, map);
        return map;
    }

    private CompoundTag snapshot() {
        var tag = new CompoundTag();
        tag.putInt("format", FORMAT);
        var sections = new ListTag();
        for (var entry : tiles.long2ObjectEntrySet()) {
            var section = new CompoundTag();
            section.putLong("key", entry.getLongKey());
            section.putByteArray("cells", entry.getValue().pack());
            sections.add(section);
        }
        tag.put("sections", sections);
        var houses = new CompoundTag();
        for (var entry : homes.long2ObjectEntrySet()) {
            if (entry.getValue().tier() > 0)
                houses.put(Long.toString(entry.getLongKey()), entry.getValue().snapshot());
        }
        tag.put("houses", houses);
        return tag;
    }

    private static WalkingMap read(CompoundTag tag) {
        var map = new WalkingMap();
        int format = tag.getIntOr("format", 0);
        if (format < 1 || format > FORMAT) return map;
        map.restoredHomes = tag.getCompoundOrEmpty("houses");
        if (format != FORMAT) return map;
        for (var entry : tag.getListOrEmpty("sections")) {
            if (map.tiles.size() >= LIMIT) break;
            var section = entry.asCompound().orElse(null);
            if (section == null || !section.contains("key")) continue;
            var tile = section.getByteArray("cells").map(WalkingTile::unpack).orElse(null);
            if (tile != null) map.tiles.put(section.getLongOr("key", 0), tile);
        }
        return map;
    }

    private record Window(BlockPos center, long version) {}

    /// Ищет ранее подключённую карту без обращения к хранилищу мира.
    /// @param level Серверное измерение.
    /// @return Активная карта или null до подключения.
    public static WalkingMap existing(ServerLevel level) { return ACTIVE.get(level); }

    /// Подключает дорожную сеть для оценки клеток и пересмотра кеша маршрутов.
    /// @param roads Дорожная сеть этого измерения.
    public void useRoads(VillageRoads roads) { this.roads = roads; }

    long revision() { return revision + (roads == null ? 0 : roads.revision()); }

    private static long key(int x, int y, int z) {
        return BlockPos.asLong(x >> 3, y >> 3, z >> 3);
    }

    /// Сбрасывает измерения вокруг изменившегося блока и обновляет состояние дверей.
    /// @param level Серверное измерение.
    /// @param pos Позиция изменившегося блока.
    public static void invalidate(ServerLevel level, BlockPos pos) {
        var map = existing(level);
        if (map == null) return;
        if (map.roads != null && map.roads.near(pos, 1)) map.revision++;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        var nearby = map.zones.get(key(x, 0, z));
        if (nearby != null) {
            for (int i = 0; i < nearby.size(); i++) {
                if (nearby.get(i).doorChanged(level, pos)) {
                    map.revision++;
                    map.setDirty();
                }
            }
        }
        map.clear(x, y + 1, z, false);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean neighbor = dx != 0 || dz != 0;
                map.clear(x + dx, y, z + dz, neighbor);
                map.clear(x + dx, y - 1, z + dz, neighbor);
            }
        }
        for (var direction : Direction.Plane.HORIZONTAL) {
            for (int dy = 1; dy <= SAFE_DROP + 1; dy++)
                map.clear(x + direction.getStepX(), y + dy, z + direction.getStepZ(), true);
        }
    }

    private void clear(int x, int y, int z, boolean neighbor) {
        var tile = tiles.get(key(x, y, z));
        if (tile == null) return;
        int slot = WalkingTile.slot(x, y, z);
        short old = tile.heightCode(slot);
        if (old == 0 || neighbor && old == EMPTY) return;
        tile.forget(slot, ++edits);
        setDirty();
        if (old != EMPTY) revision++;
    }

    /// Измеряет ещё неизвестные клетки поблизости и проверяет путь при изменениях поверхности.
    /// @param level Серверное измерение.
    /// @param worker Житель, вокруг которого обновляется карта.
    /// @param data Сохраняемое состояние жителя.
    public void observe(ServerLevel level, Villager worker, CompoundTag data) {
        if (data.contains("plot") && !LivingVillages.archer(worker)) {
            int tier = Blueprint.constructionTier(data);
            boolean building = data.getIntOr("tier", 0) == 0 || data.contains("target") || data.contains("building");
            var house = homes.get(data.getLongOr("plot", 0));
            if (house != null) house.observeBuilder(worker, data);
            if (house != null && (house.tier() != tier || house.building() != building)) {
                house.update(level, Blueprint.series(data).at(tier), building);
                worker.getNavigation().stop();
                setDirty();
                revision++;
                edits++;
            }
        }
        var center = worker.blockPosition();
        var previous = observers.get(worker);
        boolean moved = previous == null || !previous.center().equals(center);
        if (!moved && previous.version() == edits) return;
        int minX = center.getX() - HALF, minZ = center.getZ() - HALF, minY = center.getY() - HEIGHT;
        int maxX = minX + 7, maxZ = minZ + 7, maxY = center.getY() + HEIGHT;
        var cursor = new BlockPos.MutableBlockPos();
        boolean nearbyEdit = false;
        for (int x = minX & ~7; x <= maxX; x += 8) {
            for (int z = minZ & ~7; z <= maxZ; z += 8) {
                if (!level.hasChunkAt(x, z)) continue;
                for (int y = minY & ~7; y <= maxY; y += 8) {
                    long id = key(x, y, z);
                    var tile = tiles.getAndMoveToLast(id);
                    if (tile == null) {
                        if (tiles.size() >= LIMIT) {
                            tiles.removeFirst();
                            revision++;
                        }
                        tile = new WalkingTile();
                        tiles.put(id, tile);
                    } else if (!moved && !tile.changedSince(previous.version())) continue;
                    if (!moved) nearbyEdit = true;
                    int low = Math.max(minY, y) - y, high = Math.min(maxY, y + 7) - y;
                    int mask = ((2 << high) - 1) & (-1 << low);
                    for (int i = Math.max(minX, x); i <= Math.min(maxX, x + 7); i++) {
                        for (int k = Math.max(minZ, z); k <= Math.min(maxZ, z + 7); k++) {
                            int column = WalkingTile.slot(i, 0, k);
                            int missing = tile.missingInColumn(column, mask);
                            if (missing == 0) continue;
                            setDirty();
                            for (; missing != 0; missing &= missing - 1) {
                                int bit = Integer.numberOfTrailingZeros(missing);
                                short cell = measure(level, cursor.set(i, y + bit, k));
                                tile.remember(column, bit, cell);
                                if (cell != EMPTY) revision++;
                            }
                        }
                    }
                }
            }
        }
        observers.put(worker, new Window(center.immutable(), edits));
        if (moved || nearbyEdit) avoidObstacles(level, worker);
    }

    private void avoidObstacles(ServerLevel level, Villager worker) {
        var navigation = worker.getNavigation();
        var path = navigation.getPath();
        if (path == null || path.isDone()) return;
        int first = path.getNextNodeIndex();
        for (int i = first; i < Math.min(first + HALF, path.getNodeCount()); i++) {
            var node = path.getNode(i);
            if (Worker.verticalTrapdoor(level, node.asBlockPos())) {
                navigation.stop();
                return;
            }
            if (scored(node.type) && cost(level, node.asBlockPos()) > node.costMalus + .5f) {
                navigation.recomputePath();
                return;
            }
        }
    }

    /// Проверяет, применяется ли стоимость карты к этому типу навигационной клетки.
    /// @param type Тип клетки, вычисленный навигацией Minecraft.
    /// @return true, если тип учитывает предпочтения карты.
    public static boolean scored(PathType type) {
        return type == PathType.WALKABLE || type == PathType.WALKABLE_DOOR
            || type == PathType.WATER_BORDER || type == PathType.FIRE_IN_NEIGHBOR;
    }

    private void forEachZone(PlotLayout lot, java.util.function.LongConsumer action) {
        for (int x = lot.minX() & ~7; x <= lot.maxX(); x += 8) {
            for (int z = lot.minZ() & ~7; z <= lot.maxZ(); z += 8) action.accept(key(x, 0, z));
        }
    }

    // Только реестр участков определяет, какие сохранённые проходы ещё существуют.
    /// Освобождает временные данные домов после регистрации участков измерения.
    public void finishLoading() {
        restoredHomes = null;
    }

    /// Регистрирует участок и восстанавливает состояние проходов из сохранения.
    /// @param lot Положение и поворот участка в мире.
    public void add(PlotLayout lot) {
        var zone = new HousePassage(lot);
        long origin = lot.origin().asLong();
        if (restoredHomes != null) zone.restore(restoredHomes.getCompoundOrEmpty(Long.toString(origin)));
        homes.put(origin, zone);
        forEachZone(lot, id -> zones.computeIfAbsent(id, ignored -> new ArrayList<>()).add(zone));
        revision++;
    }

    /// Ищет активную стройку, которой принадлежит клетка.
    /// @param pos Положение ног в блоках мира.
    /// @return Стройка или null при свободном проходе.
    public ConstructionSite siteAt(BlockPos pos) {
        var nearby = zones.get(key(pos.getX(), 0, pos.getZ()));
        if (nearby != null) for (var house : nearby) {
            var site = house.siteAt(pos);
            if (site != null) return site;
        }
        return null;
    }

    /// Проверяет, находится ли клетка внутри дома на указанном участке.
    /// @param origin Начало участка в блоках мира.
    /// @param feet Положение ног в блоках мира.
    /// @return true для внутренней клетки известного дома.
    public boolean indoors(BlockPos origin, BlockPos feet) {
        var house = homes.get(origin.asLong());
        return house != null && house.indoors(feet);
    }

    /// Снимает участок с карты и удаляет его зоны предпочтения.
    /// @param lot Участок, который требуется убрать.
    public void remove(PlotLayout lot) {
        var zone = homes.remove(lot.origin().asLong());
        if (zone == null) return;
        if (zone.tier() > 0) setDirty();
        forEachZone(lot, id -> {
            var nearby = zones.get(id);
            if (nearby == null) return;
            nearby.remove(zone);
            if (nearby.isEmpty()) zones.remove(id);
        });
        revision++;
    }

    private int zoneScore(int x, int y, int z) {
        var nearby = zones.get(key(x, 0, z));
        if (nearby == null) return 0;
        int score = 0;
        for (int i = 0; i < nearby.size(); i++) {
            int local = nearby.get(i).preference(x, y, z);
            if (local == 100) return 100;
            score = Math.max(score, local);
        }
        return score;
    }

    static boolean furniture(BlockState floor) {
        return floor.hasBlockEntity() || floor.is(BlockTags.BEDS) || floor.is(BlockTags.ANVIL)
            || floor.getBlock() instanceof WorkstationBlock || floor.is(Blocks.CRAFTING_TABLE) || floor.is(Blocks.FLETCHING_TABLE)
            || floor.is(Blocks.CARTOGRAPHY_TABLE) || floor.is(Blocks.SMITHING_TABLE)
            || floor.is(Blocks.LOOM) || floor.is(Blocks.STONECUTTER) || floor.is(Blocks.GRINDSTONE);
    }

    private static boolean obstruction(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getBlock() instanceof DoorBlock
            || state.is(Blocks.LADDER)) return false;
        var shape = state.getCollisionShape(level, pos);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) >= .9;
    }

    private static int surroundings(ServerLevel level, BlockPos feet) {
        boolean obstacle = false;
        var p = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                p.setWithOffset(feet, dx, 0, dz);
                if (!level.isLoaded(p)) continue;
                var state = level.getBlockState(p);
                if (state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()
                    && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    && (state.getValue(DoorBlock.FACING).getAxis() == Direction.Axis.X ? dz == 0 : dx == 0)) return 4;
                if (!obstacle && obstruction(level, p, state)) {
                    var upper = p.above();
                    obstacle = obstruction(level, upper, level.getBlockState(upper));
                }
            }
        }
        return obstacle ? 5 : 2;
    }

    private static boolean hazardousEdge(ServerLevel level, BlockPos feet) {
        var side = new BlockPos.MutableBlockPos();
        for (var direction : Direction.Plane.HORIZONTAL) {
            side.setWithOffset(feet, direction);
            if (level.isLoaded(side) && exposed(level, side)) return true;
        }
        return false;
    }

    private static boolean exposed(ServerLevel level, BlockPos.MutableBlockPos side) {
        for (int depth = 0; depth <= SAFE_DROP + 1; depth++) {
            var state = level.getBlockState(side);
            var shape = state.getCollisionShape(level, side);
            if (!shape.isEmpty()) return depth - shape.max(Direction.Axis.Y) > SAFE_DROP;
            var fluid = state.getFluidState();
            if (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA)) return true;
            side.move(Direction.DOWN);
        }
        return true;
    }

    // В младших пяти битах высота опоры в шестнадцатых блока, выше — тип поверхности.
    private static short measure(ServerLevel level, BlockPos feet) {
        var below = feet.below();
        var floor = level.getBlockState(below);
        var state = level.getBlockState(feet);
        boolean ladder = state.is(Blocks.LADDER);
        boolean doorway = state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()
            && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        if (!ladder && floor.isAir()) return EMPTY;
        if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)
            || !doorway && !ladder && !state.getCollisionShape(level, feet).isEmpty()) return EMPTY;
        var above = feet.above();
        var head = level.getBlockState(above);
        if (head.is(BlockTags.FIRE) || !head.getFluidState().isEmpty()
            || !(doorway && head.is(state.getBlock())) && !head.is(Blocks.LADDER) && !head.getCollisionShape(level, above).isEmpty()) return EMPTY;
        if (ladder) return (3 << 5) | 16;
        boolean furniture = furniture(floor);
        boolean stairs = floor.is(BlockTags.STAIRS);
        boolean road = floor.is(Blocks.DIRT_PATH);
        if (!furniture && !stairs && !road && !floor.is(BlockTags.SLABS)
            && !floor.isFaceSturdy(level, below, Direction.UP)) return EMPTY;
        var shape = floor.getCollisionShape(level, below);
        if (shape.isEmpty()) return EMPTY;
        int height = (int)Math.round(16 * shape.max(Direction.Axis.Y));
        if (height <= 0 || height > 16) return EMPTY;
        int type = hazardousEdge(level, feet) ? HAZARD : furniture ? 1 : road || doorway || stairs ? 4 : surroundings(level, feet);
        return (short)((type << 5) | height);
    }

    int cell(int x, int y, int z) {
        var tile = tiles.get(key(x, y, z));
        return tile == null ? 0 : tile.heightCode(WalkingTile.slot(x, y, z));
    }

    int reportCell(ServerLevel level, int x, int y, int z) {
        int known = cell(x, y, z);
        return known == 0 && plannedRoad(level, x, y, z) ? measure(level, new BlockPos(x, y, z)) : known;
    }

    private boolean plannedRoad(ServerLevel level, int x, int y, int z) {
        if (!roadColumn(x, z) || !level.hasChunkAt(x, z)) return false;
        return TerrainSurface.above(level, x, z).getY() == y;
    }

    private boolean roadColumn(int x, int z) {
        if (roads != null && roads.containsColumn(x, z)) return true;
        var nearby = zones.get(key(x, 0, z));
        if (nearby != null) {
            for (var house : nearby) if (house.roadContains(x, z)) return true;
        }
        return false;
    }

    int score(ServerLevel level, int x, int y, int z, int cell) {
        if (cell <= 0) return 50;
        int type = cell >> 5;
        if (type == HAZARD) return 0;
        if (type == 1) return -1;
        if (type == 4 || plannedRoad(level, x, y, z)) return 100;
        int zone = zoneScore(x, y, z);
        if (zone > 0) return zone;
        return type == 5 ? 0 : type == 3 ? 85 : 50;
    }

    /// Проверяет опасность у ног, используя сохранённое измерение или текущий мир.
    /// @param level Серверное измерение.
    /// @param feet Положение ног в блоках мира.
    /// @return true, если клетка опасна для пешего прохода.
    public boolean hazard(ServerLevel level, BlockPos feet) {
        int known = cell(feet.getX(), feet.getY(), feet.getZ());
        if (known > 0) return known >> 5 == HAZARD;
        return level.isLoaded(feet) && !level.getBlockState(feet).is(Blocks.LADDER) && hazardousEdge(level, feet);
    }

    /// Возвращает поправку к стоимости пути с учётом поверхности, дороги и опасности.
    /// @param level Серверное измерение.
    /// @param feet Положение ног в блоках мира.
    /// @return Поправка для вычисления маршрута Minecraft.
    public float cost(ServerLevel level, BlockPos feet) {
        if (hazard(level, feet)) return HAZARD_COST;
        int x = feet.getX(), y = feet.getY(), z = feet.getZ();
        int score = score(level, x, y, z, reportCell(level, x, y, z));
        if (score < 0) return 10f;
        if (score == 0) return 2.5f;
        return (100 - score) / 65f;
    }
}
