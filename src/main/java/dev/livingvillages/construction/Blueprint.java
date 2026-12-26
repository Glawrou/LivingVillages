package dev.livingvillages.construction;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.resident.guard.GuardPost;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.trade.Trade;
import dev.livingvillages.workstation.Workstations;
import java.io.IOException;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/// Повёрнутый чертёж дома с блоками, входом и данными для строительства.
/// @param trade Профессия ремесленного дома или null для чертежа лесоруба и лучника.
/// @param tier Уровень дома.
/// @param wood Семейство древесины для замены блоков шаблона.
/// @param rotation Поворот шаблона в мире.
/// @param legacy Используется ли старый каталог.
/// @param authoredDetails Включены ли оформительские блоки шаблона.
/// @param parts Блоки чертежа в порядке строительства.
/// @param bill Необходимые предметы и их количество.
/// @param table Рабочий блок.
/// @param chests Блоки сундуков.
/// @param beds Координаты кроватей относительно начала дома.
/// @param entry Координаты входа относительно начала дома.
public record Blueprint(Trade trade, int tier, Wood wood, Rotation rotation, boolean legacy, boolean authoredDetails,
                 List<Part> parts, Map<Item, Integer> bill, Part table,
                 List<Part> chests, List<BlockPos> beds, BlockPos entry) {
    /// Наибольший уровень доступного чертежа дома лесоруба.
    public static final int LAST = 16;
    private static final int LAST_LEGACY = 11;
    private static final String CATALOG = "woodCatalog";
    private static final String TARGET_CATALOG = "woodTargetCatalog";
    private static final String DETAILS = "authoredDetails";
    private static final String TARGET_DETAILS = "targetAuthoredDetails";
    private static final int SURFACE = 20;
    private static final Set<String> ALLOWED = Set.of("air", "oak_planks", "oak_log", "oak_slab",
        "oak_stairs", "oak_fence", "oak_door", "oak_trapdoor", "oak_leaves", "oak_wall_sign",
        "oak_hanging_sign", "crafting_table", "chest", "white_bed", "wall_torch", "torch", "lantern",
        "fletching_table", "cobblestone", "cobblestone_stairs", "stone_bricks", "stone_stairs",
        "white_carpet", "ladder", "potted_dandelion", "glass_pane", "stone_brick_stairs",
        "bookshelf", "chiseled_bookshelf", "hay_block", "stripped_oak_log", "white_terracotta",
        "cyan_terracotta", "chiseled_deepslate", "chiseled_stone_bricks", "deepslate_tiles",
        "furnace", "composter", "dirt_path", "dirt", "grass_block", "straw_bed", "oak_fence_gate",
        "cobblestone_slab", "white_banner", "white_wall_banner");

    /// Один блок чертежа относительно начала дома.
    /// @param offset Смещение блока от начала чертежа.
    /// @param state Требуемое состояние блока.
    public record Part(BlockPos offset, BlockState state) {
        boolean matches(BlockState actual) {
            return state.getBlock() instanceof GuardPost ? actual == state
                : actual.is(state.getBlock()) || Furnishings.matches(state, actual);
        }

        boolean matchesExisting(BlockState actual) {
            return matches(actual) || Groundwork.soil(state) && Groundwork.soil(actual);
        }

        /// Проверяет, относится ли блок к верхней половине двери.
        /// @return true для верхней половины двери.
        public boolean upper() {
            return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
        }

        boolean head() {
            return state.getBlock() instanceof AbstractBedBlock && state.getValue(AbstractBedBlock.PART) == BedPart.HEAD;
        }

        List<ItemStack> materials() {
            if (upper() || head() || state.isAir() || state.is(Blocks.DIRT_PATH)) return List.of();
            if (Groundwork.soil(state)) return List.of(new ItemStack(Blocks.DIRT));
            if (state.getBlock() instanceof FlowerPotBlock pot) {
                return List.of(new ItemStack(Items.FLOWER_POT), new ItemStack(pot.getPotted()));
            }
            int count = state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE ? 2 : 1;
            Item item = state.is(Blocks.WALL_TORCH) ? Items.TORCH : state.getBlock().asItem();
            if (item == Items.AIR) throw new IllegalArgumentException("Missing item for " + state);
            return List.of(new ItemStack(item, count));
        }

        private int order() {
            var block = state.getBlock();
            if (state.isAir()) return 0;
            if (upper() || head()) return 4;
            if (block instanceof SignBlock) return 5;
            if (block instanceof AbstractBedBlock || block instanceof DoorBlock || block instanceof LadderBlock
                || block instanceof TorchBlock || block instanceof LanternBlock || block instanceof CarpetBlock
                || block instanceof FlowerPotBlock) return 3;
            return 1;
        }
    }

    /// Собирает все блоки чертежа, включая рабочее место и сундуки.
    /// @return Новый список блоков с локальными координатами.
    public List<Part> footprint() {
        var all = new ArrayList<>(parts);
        all.add(table);
        all.addAll(chests);
        return all;
    }

    private record Key(Trade trade, int tier, Wood wood, Rotation rotation, boolean masonry, boolean legacy,
                       boolean authoredDetails, boolean woodenStation) {}
    private static final Map<Key, Blueprint> CACHE = new HashMap<>();

    /// Возвращает чертёж лесоруба из текущего каталога.
    /// @param tier Уровень дома от 1 до {@link #LAST}.
    /// @param wood Семейство древесины.
    /// @param rotation Индекс поворота от 0 до 3.
    /// @return Загруженный чертёж в выбранном повороте.
    /// @throws IllegalArgumentException Если уровень выходит за допустимые границы.
    public static Blueprint get(int tier, Wood wood, int rotation) {
        return get(null, tier, wood, rotation, false, false, true, true);
    }

    private static Blueprint get(Trade trade, int tier, Wood wood, int rotation, boolean masonry, boolean legacy,
            boolean authoredDetails, boolean woodenStation) {
        if (tier < 1 || tier > LAST) throw new IllegalArgumentException("Invalid tier " + tier);
        boolean useLegacy = trade == null && tier <= LAST_LEGACY && legacy;
        return CACHE.computeIfAbsent(new Key(trade, tier, wood, Rotation.values()[rotation], masonry, useLegacy,
            authoredDetails, woodenStation), Blueprint::load);
    }

    /// Набор чертежей дома по уровням для выбранной профессии и поворота.
    /// @param trade Профессия или null для чертежей лесоруба и лучника.
    /// @param wood Семейство выбранной древесины.
    /// @param rotation Индекс поворота от 0 до 3.
    /// @param masonry Нужно ли применять каменный вариант оформления.
    /// @param current Уровень действующего дома или 0 до строительства.
    /// @param legacy Использует ли действующий дом старый каталог.
    /// @param legacyTarget Использует ли целевой дом старый каталог.
    /// @param authoredDetails Показывает ли действующий чертёж оформительские блоки.
    /// @param targetAuthoredDetails Показывает ли целевой чертёж оформительские блоки.
    /// @param woodenStation Использует ли действующий ремесленный дом деревянную станцию.
    public record Series(Trade trade, Wood wood, int rotation, boolean masonry, int current, boolean legacy, boolean legacyTarget,
                  boolean authoredDetails, boolean targetAuthoredDetails, boolean woodenStation) {
        /// Возвращает чертёж из каталога действующего или целевого дома.
        /// @param tier Уровень требуемого чертежа.
        /// @return Чертёж с настройками этой серии.
        public Blueprint at(int tier) {
            return get(trade, tier, wood, rotation, masonry, tier == current ? legacy : legacyTarget,
                tier == current ? authoredDetails : targetAuthoredDetails, trade == null || tier != current || woodenStation);
        }

        Blueprint tradeTarget(int tier) {
            return get(trade, tier, wood, rotation, masonry, false,
                tier == current ? authoredDetails : targetAuthoredDetails, true);
        }

        /// Определяет изменения блоков при переходе на следующий уровень.
        /// @param next Целевой уровень чертежа.
        /// @return План различий между текущим и целевым домом.
        public Upgrade upgrade(int next) {
            return Upgrade.between(current == 0 ? null : at(current), at(next));
        }
    }

    /// Читает из сохранённого состояния параметры действующего и целевого чертежей.
    /// @param data Состояние жителя.
    /// @return Серия чертежей для его текущего проекта.
    public static Series series(CompoundTag data) {
        return new Series(Trade.of(data), Wood.of(data), data.getIntOr("rotation", 0), data.getBooleanOr("masonry", false),
            data.getIntOr("tier", 0), data.getIntOr(CATALOG, 1) == 0, data.getIntOr(TARGET_CATALOG, 1) == 0,
            data.getBooleanOr(DETAILS, true), data.getBooleanOr(TARGET_DETAILS, true), Workstations.woodenTrade(data));
    }

    /// Восстанавливает отсутствующие признаки каталога и оформления для старых сохранений.
    /// @param data Изменяемое состояние жителя.
    public static void migrateCatalog(CompoundTag data) {
        boolean working = data.contains("building") || data.contains("target")
            || data.getCompoundOrEmpty("tradeProject").contains("phase");
        if (!data.contains(CATALOG)) {
            data.putInt(CATALOG, data.getIntOr("tier", 0) > 0 ? 0 : 1);
            if (working) data.putInt(TARGET_CATALOG, 0);
        }
        if (!data.contains(DETAILS)) {
            data.putBoolean(DETAILS, data.getIntOr("tier", 0) == 0);
            if (working) data.putBoolean(TARGET_DETAILS, false);
        }
    }

    /// Записывает версию текущего чертежа и признаки оформления в состояние.
    /// @param data Изменяемое состояние жителя.
    public void rememberCatalog(CompoundTag data) {
        data.putInt(CATALOG, legacy ? 0 : 1);
        data.remove(TARGET_CATALOG);
        data.putBoolean(DETAILS, authoredDetails);
        data.remove(TARGET_DETAILS);
    }

    /// Переносит сохранённые признаки каталога дома в другую запись.
    /// @param source Исходное состояние дома.
    /// @param destination Изменяемая запись назначения.
    public static void copyCatalog(CompoundTag source, CompoundTag destination) {
        migrateCatalog(source);
        destination.putInt(CATALOG, source.getIntOr(CATALOG, 1));
        if (source.contains(TARGET_CATALOG)) destination.putInt(TARGET_CATALOG, source.getIntOr(TARGET_CATALOG, 1));
        else destination.remove(TARGET_CATALOG);
        destination.putBoolean(DETAILS, source.getBooleanOr(DETAILS, true));
        if (source.contains(TARGET_DETAILS)) destination.putBoolean(TARGET_DETAILS, source.getBooleanOr(TARGET_DETAILS, true));
        else destination.remove(TARGET_DETAILS);
    }

    /// Возвращает чертёж действующего дома по состоянию жителя.
    /// @param data Состояние жителя.
    /// @return Чертёж текущего уровня с поворотом и оформлением из сохранения.
    public static Blueprint current(CompoundTag data) {
        return series(data).at(data.getIntOr("tier", 1));
    }

    /// Возвращает направление из двери наружу после поворота чертежа.
    /// @return Горизонтальное направление фасада.
    public net.minecraft.core.Direction front() {
        // У шахтёра створка ориентирована внутрь. Дорожка и вывеска находятся к северу от двери.
        return rotation.rotate(net.minecraft.core.Direction.NORTH);
    }

    /// Определяет уровень чертежа, который требуется использовать на текущем этапе работ.
    /// @param data Состояние жителя и проекта.
    /// @return Уровень дома для строительства или ремонта.
    public static int constructionTier(CompoundTag data) {
        return data.getIntOr("target", Math.max(1, data.getIntOr("tier", 0)));
    }

    private static Blueprint load(Key key) {
        String prefix = key.trade == null ? "wood_man" : key.trade.id();
        int width = key.trade == null ? 9 : key.trade.width();
        var sourceStation = key.trade == null ? Blocks.CRAFTING_TABLE : key.trade.legacyStation();
        var station = key.trade == null ? LivingVillages.workstations().chopping()
            : key.woodenStation ? key.trade.station() : key.trade.legacyStation();
        String catalog = key.legacy ? "legacy/" : "";
        String path = "/data/livingvillages/structure/" + catalog + prefix + "_house_level_" + key.tier + ".nbt";
        try (var stream = Objects.requireNonNull(Blueprint.class.getResourceAsStream(path))) {
            var tag = NbtIo.readCompressed(stream, NbtAccounter.create(2 * 1024 * 1024));
            if (!vector(tag, "size").equals(new BlockPos(width, 40, width)) || tag.getIntOr("surface", -1) != SURFACE
                || tag.getIntOr("tier", 0) != key.tier) throw new IOException("Size, tier or surface");
            List<BlockState> palette = new ArrayList<>();
            for (var entry : tag.getListOrEmpty("palette")) {
                var raw = entry.asCompound().orElseThrow();
                String id = raw.getStringOr("id", "");
                if (!id.equals("livingvillages:guard_post") && !(key.trade == null && id.equals("livingvillages:chopping_block"))
                    && (!id.startsWith("minecraft:") || !ALLOWED.contains(id.substring(10)))) throw new IOException(id);
                var state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, raw);
                if (state.is(sourceStation)) state = station.withPropertiesOf(state);
                if (!key.authoredDetails && state.is(Blocks.STRAW_BED))
                    state = Blocks.BED.pick(net.minecraft.world.item.DyeColor.WHITE).withPropertiesOf(state);
                if (id.startsWith("minecraft:oak_")) {
                    var block = key.wood.block(id.substring(14));
                    if (block == null || block == Blocks.AIR) throw new IOException("Wood variant " + id);
                    state = block.withPropertiesOf(state);
                }
                if (id.equals("minecraft:stripped_oak_log"))
                    state = key.wood.strippedLog().withPropertiesOf(state);
                if (key.masonry) {
                    var replacement = switch (id) {
                        case "minecraft:oak_log", "minecraft:stripped_oak_log", "minecraft:dirt_path" -> Blocks.CUT_SANDSTONE;
                        case "minecraft:oak_planks" -> Blocks.SANDSTONE;
                        case "minecraft:oak_slab" -> Blocks.SANDSTONE_SLAB;
                        case "minecraft:oak_stairs" -> Blocks.SANDSTONE_STAIRS;
                        default -> null;
                    };
                    if (replacement != null) state = replacement.withPropertiesOf(state);
                }
                if (state.isAir() && !id.equals("minecraft:air")) throw new IOException("Unknown block " + id);
                palette.add(state.rotate(key.rotation));
            }
            Set<BlockPos> seen = new HashSet<>();
            List<Part> parts = new ArrayList<>(), chests = new ArrayList<>();
            List<BlockPos> beds = new ArrayList<>();
            Map<Item, Integer> bill = new HashMap<>();
            Part bench = null;
            BlockPos door = null;
            int signs = 0;
            for (var entry : tag.getListOrEmpty("blocks")) {
                var block = entry.asCompound().orElseThrow();
                var local = vector(block, "pos");
                if (local.getX() < 0 || local.getY() < 0 || local.getZ() < 0 || local.getX() >= width
                    || local.getZ() >= width || local.getY() >= 40 || !seen.add(local)) throw new IOException("Position");
                var state = palette.get(block.getIntOr("state", -1));
                if (Groundwork.soil(state) && (!key.authoredDetails || local.getY() < SURFACE)) continue;
                var offset = rotate(local.below(SURFACE), key.rotation, width);
                if (state.isAir() && offset.getY() >= 0) throw new IOException("Outdoor air");
                var part = new Part(offset, state);
                if (key.trade == null && offset.getY() < 0 && (state.is(station) || state.is(Blocks.CHEST))) {
                    parts.add(new Part(offset, Blocks.AIR.defaultBlockState()));
                }
                if (state.is(station)) {
                    if (bench != null) throw new IOException("Second bench");
                    bench = part;
                } else if (state.is(Blocks.CHEST)) chests.add(part);
                else {
                    if (state.getBlock() instanceof DoorBlock && !part.upper()) door = offset;
                    if (part.head()) beds.add(offset);
                    if (state.getBlock() instanceof SignBlock) signs++;
                    for (var material : part.materials()) bill.merge(material.getItem(), material.getCount(), Integer::sum);
                    parts.add(part);
                }
            }
            if (door == null || bench == null || chests.isEmpty() || signs != 1) throw new IOException("Incomplete house");
            HouseAllocation.orderBeds(beds, bench.offset(), parts);
            parts.sort(Comparator.comparingInt(Part::order).thenComparingInt(p ->
                p.state().isAir() ? -p.offset().getY() : p.offset().getY()));
            return new Blueprint(key.trade, key.tier, key.wood, key.rotation, key.legacy, key.authoredDetails,
                List.copyOf(parts), Map.copyOf(bill), bench,
                List.copyOf(chests), List.copyOf(beds), door);
        } catch (IOException ex) {
            throw new IllegalStateException(path + " " + ex.getMessage(), ex);
        }
    }

    private static BlockPos rotate(BlockPos pos, Rotation rotation, int width) {
        return switch (rotation) {
            case NONE -> pos;
            case CLOCKWISE_90 -> new BlockPos(width - 1 - pos.getZ(), pos.getY(), pos.getX());
            case CLOCKWISE_180 -> new BlockPos(width - 1 - pos.getX(), pos.getY(), width - 1 - pos.getZ());
            case COUNTERCLOCKWISE_90 -> new BlockPos(pos.getZ(), pos.getY(), width - 1 - pos.getX());
        };
    }

    private static BlockPos vector(CompoundTag tag, String key) throws IOException {
        var coords = tag.getListOrEmpty(key);
        if (coords.size() != 3) throw new IOException(key);
        return new BlockPos(coords.getIntOr(0, -1), coords.getIntOr(1, -1), coords.getIntOr(2, -1));
    }
}
