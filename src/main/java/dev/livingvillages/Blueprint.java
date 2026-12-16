package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import java.io.IOException;
import java.util.*;

record Blueprint(List<Part> parts, Map<Item, Integer> bill) {
    record Part(BlockPos offset, BlockState state) {
        boolean upper() {
            return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
        }
    }

    private record Key(int tier, Wood wood, Rotation rotation) {}
    private static final Map<Key, Blueprint> CACHE = new HashMap<>();

    static Blueprint get(int tier, Wood wood, int rotation) {
        return CACHE.computeIfAbsent(new Key(tier, wood, Rotation.values()[rotation]), Blueprint::load);
    }

    private static Blueprint load(Key key) {
        String path = "/data/livingvillages/structure/house" + key.tier + ".nbt";
        try (var stream = Objects.requireNonNull(Blueprint.class.getResourceAsStream(path))) {
            var tag = NbtIo.readCompressed(stream, NbtAccounter.create(1024 * 1024));
            var size = vector(tag, "size");
            int width = size.getX();
            if (width != size.getZ() || width > 9 || width < 3 || size.getY() > 12) throw new IOException("Size");
            ListTag palette = tag.getListOrEmpty("palette");
            Set<BlockPos> seen = new HashSet<>();
            List<Part> parts = new ArrayList<>();
            Map<Item, Integer> bill = new HashMap<>();
            for (var entry : tag.getListOrEmpty("blocks")) {
                var block = entry.asCompound().orElseThrow();
                var local = vector(block, "pos");
                if (local.getX() < 0 || local.getY() < 0 || local.getZ() < 0 || local.getX() >= width
                    || local.getZ() >= width || local.getY() >= size.getY() || !seen.add(local)) throw new IOException("Position");
                var raw = palette.getCompoundOrEmpty(block.getIntOr("state", -1));
                var state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, raw);
                var name = raw.getStringOr("id", "");
                if (!name.startsWith("minecraft:oak_") || state.isAir()) throw new IOException("Palette");
                var replacement = key.wood.block(name.substring("minecraft:oak_".length()));
                int mid = width / 2;
                var offset = local.offset(-mid, 0, -mid).rotate(key.rotation).offset(5, 0, 5);
                var part = new Part(offset, replacement.withPropertiesOf(state).rotate(key.rotation));
                if (!part.upper()) bill.merge(replacement.asItem(), 1, Integer::sum);
                parts.add(part);
            }
            if (!seen.contains(vector(tag, "entry")) || parts.isEmpty()) throw new IOException("Entry");
            return new Blueprint(List.copyOf(parts), Map.copyOf(bill));
        } catch (IOException e) {
            throw new IllegalStateException(path + " " + e.getMessage(), e);
        }
    }

    private static BlockPos vector(CompoundTag tag, String key) throws IOException {
        var coords = tag.getListOrEmpty(key);
        if (coords.size() != 3) throw new IOException(key);
        return new BlockPos(coords.getIntOr(0, -1), coords.getIntOr(1, -1), coords.getIntOr(2, -1));
    }
}
