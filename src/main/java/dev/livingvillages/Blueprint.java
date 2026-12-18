package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.io.IOException;
import java.util.*;

record Blueprint(int tier, Wood wood, Rotation rotation, List<Part> parts, Map<Item, Integer> bill, Part table,
                 List<Part> chests, List<BlockPos> beds, BlockPos entry) {
    static final int LAST = 11;
    private static final int SURFACE = 20;
    private static final Set<String> ALLOWED = Set.of("air", "oak_planks", "oak_log", "oak_slab",
        "oak_stairs", "oak_fence", "oak_door", "oak_trapdoor", "oak_leaves", "oak_wall_sign",
        "oak_hanging_sign", "crafting_table", "chest", "white_bed", "wall_torch", "torch", "lantern",
        "fletching_table", "cobblestone", "cobblestone_stairs", "stone_bricks", "stone_stairs",
        "white_carpet", "ladder", "potted_dandelion");

    record Part(BlockPos offset, BlockState state) {
        boolean matches(BlockState actual) {
            return state.getBlock() instanceof GuardPost ? actual == state
                : actual.is(state.getBlock()) || Furnishings.matches(state, actual);
        }

        boolean upper() {
            return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
        }

        boolean head() {
            return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD;
        }

        List<ItemStack> materials() {
            if (upper() || head() || state.isAir()) return List.of();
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
            if (block instanceof BedBlock || block instanceof DoorBlock || block instanceof LadderBlock
                || block instanceof TorchBlock || block instanceof LanternBlock || block instanceof CarpetBlock
                || block instanceof FlowerPotBlock) return 3;
            return 1;
        }
    }

    Blueprint previous() {
        return get(tier - 1, wood, rotation.ordinal());
    }

    List<Part> footprint() {
        var all = new ArrayList<>(parts);
        all.add(table);
        all.addAll(chests);
        return all;
    }

    private record Key(int tier, Wood wood, Rotation rotation) {}
    private static final Map<Key, Blueprint> CACHE = new HashMap<>();

    static Blueprint get(int tier, Wood wood, int rotation) {
        if (tier < 1 || tier > LAST) throw new IllegalArgumentException("Invalid tier " + tier);
        return CACHE.computeIfAbsent(new Key(tier, wood, Rotation.values()[rotation]), Blueprint::load);
    }

    record Series(Wood wood, int rotation) {
        Blueprint at(int tier) {
            return get(tier, wood, rotation);
        }
    }

    static Series series(CompoundTag data) {
        return new Series(Wood.of(data), data.getIntOr("rotation", 0));
    }

    static Blueprint current(CompoundTag data) {
        return series(data).at(data.getIntOr("tier", 1));
    }

    static int constructionTier(CompoundTag data) {
        return data.getIntOr("target", Math.max(1, data.getIntOr("tier", 0)));
    }

    private static Blueprint load(Key key) {
        String path = "/data/livingvillages/structure/wood_man_house_level_" + key.tier + ".nbt";
        try (var stream = Objects.requireNonNull(Blueprint.class.getResourceAsStream(path))) {
            var tag = NbtIo.readCompressed(stream, NbtAccounter.create(2 * 1024 * 1024));
            if (!vector(tag, "size").equals(new BlockPos(9, 40, 9)) || tag.getIntOr("surface", -1) != SURFACE
                || tag.getIntOr("tier", 0) != key.tier) throw new IOException("Size, tier or surface");
            List<BlockState> palette = new ArrayList<>();
            for (var entry : tag.getListOrEmpty("palette")) {
                var raw = entry.asCompound().orElseThrow();
                String id = raw.getStringOr("id", "");
                if (!id.equals("livingvillages:guard_post")
                    && (!id.startsWith("minecraft:") || !ALLOWED.contains(id.substring(10)))) throw new IOException(id);
                var state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, raw);
                if (id.startsWith("minecraft:oak_")) {
                    var block = key.wood.block(id.substring(14));
                    if (block == null || block == Blocks.AIR) throw new IOException("Wood variant " + id);
                    state = block.withPropertiesOf(state);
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
                if (local.getX() < 0 || local.getY() < 0 || local.getZ() < 0 || local.getX() >= 9
                    || local.getZ() >= 9 || local.getY() >= 40 || !seen.add(local)) throw new IOException("Position");
                var state = palette.get(block.getIntOr("state", -1));
                var offset = PlotLayout.rotate(local.below(SURFACE), key.rotation);
                if (state.isAir() && offset.getY() >= 0) throw new IOException("Outdoor air");
                var part = new Part(offset, state);
                if (offset.getY() < 0 && (state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.CHEST))) {
                    parts.add(new Part(offset, Blocks.AIR.defaultBlockState()));
                }
                if (state.is(Blocks.CRAFTING_TABLE)) {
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
            return new Blueprint(key.tier, key.wood, key.rotation, List.copyOf(parts), Map.copyOf(bill), bench,
                List.copyOf(chests), List.copyOf(beds), door);
        } catch (IOException ex) {
            throw new IllegalStateException(path + " " + ex.getMessage(), ex);
        }
    }

    private static BlockPos vector(CompoundTag tag, String key) throws IOException {
        var coords = tag.getListOrEmpty(key);
        if (coords.size() != 3) throw new IOException(key);
        return new BlockPos(coords.getIntOr(0, -1), coords.getIntOr(1, -1), coords.getIntOr(2, -1));
    }
}
