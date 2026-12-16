package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import java.util.*;

/** Разница двух соседних уровней. Материалы разобранных частей используются повторно. */
record Upgrade(Set<BlockPos> remove, Map<Item, Integer> needed) {
    private static final Map<Blueprint, Upgrade> CACHE = new IdentityHashMap<>();

    static Upgrade to(Blueprint next) {
        return CACHE.computeIfAbsent(next, Upgrade::compare);
    }

    private static Upgrade compare(Blueprint next) {
        if (next.tier() == 1) return new Upgrade(Set.of(), next.bill());
        var old = next.previous();
        Map<BlockPos, Blueprint.Part> before = new HashMap<>();
        Map<Item, Integer> cost = new HashMap<>();
        for (var part : old.footprint()) if (!part.state().isAir()) before.put(part.offset(), part);
        for (var part : next.footprint()) {
            if (part.state().isAir()) continue;
            if (part.equals(before.get(part.offset()))) {
                before.remove(part.offset());
            } else add(cost, part, 1);
        }
        for (var part : before.values()) add(cost, part, -1);
        cost.values().removeIf(n -> n <= 0);
        return new Upgrade(Set.copyOf(before.keySet()), Map.copyOf(cost));
    }

    private static void add(Map<Item, Integer> cost, Blueprint.Part part, int sign) {
        if (part.state().is(Blocks.CRAFTING_TABLE) || part.state().is(Blocks.CHEST)) return;
        for (var stack : part.materials()) cost.merge(stack.getItem(), sign * stack.getCount(), Integer::sum);
    }
}
