package dev.livingvillages.construction;

import dev.livingvillages.site.Groundwork;
import dev.livingvillages.workstation.Workstations;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;

/// Разница двух соседних уровней. Материалы разобранных частей используются повторно.
/// @param remove Локальные координаты блоков, которые потребуется разобрать.
/// @param needed Дополнительные материалы за вычетом возвращаемых ресурсов.
public record Upgrade(Set<BlockPos> remove, Map<Item, Integer> needed) {
    private static final Map<Blueprint, Map<Blueprint, Upgrade>> CACHE = new IdentityHashMap<>();

    static Upgrade between(Blueprint old, Blueprint next) {
        return CACHE.computeIfAbsent(next, plan -> new IdentityHashMap<>())
            .computeIfAbsent(old, plan -> compare(plan, next));
    }

    private static Upgrade compare(Blueprint old, Blueprint next) {
        if (old == null) {
            var cost = new HashMap<>(next.bill());
            cost.remove(Blocks.DIRT.asItem());
            return new Upgrade(Set.of(), Map.copyOf(cost));
        }
        Map<BlockPos, Blueprint.Part> before = new HashMap<>();
        Map<Item, Integer> cost = new HashMap<>();
        for (var part : old.footprint()) if (!part.state().isAir()) before.put(part.offset(), part);
        for (var part : next.footprint()) {
            if (part.state().isAir()) continue;
            if (part.equals(before.get(part.offset()))) {
                before.remove(part.offset());
            } else add(cost, part, 1);
        }
        var nextBlocks = new HashSet<BlockPos>();
        for (var part : next.footprint()) if (!part.state().isAir()) nextBlocks.add(part.offset());
        before.values().removeIf(part -> part.state().is(Blocks.DIRT_PATH) && !nextBlocks.contains(part.offset()));
        for (var part : before.values()) add(cost, part, -1);
        cost.values().removeIf(n -> n <= 0);
        return new Upgrade(Set.copyOf(before.keySet()), Map.copyOf(cost));
    }

    private static void add(Map<Item, Integer> cost, Blueprint.Part part, int sign) {
        if (Workstations.lumberjack(part.state()) || part.state().is(Blocks.CHEST) || Groundwork.soil(part.state())) return;
        for (var stack : part.materials()) cost.merge(stack.getItem(), sign * stack.getCount(), Integer::sum);
    }
}
