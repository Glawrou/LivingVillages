package dev.livingvillages.construction;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;

/// Делит готовые сундуки по чертежу. Обе половины всегда остаются у одного жильца.
public final class HouseAllocation {
    private static final Map<Blueprint, HouseAllocation> CACHE = new IdentityHashMap<>();
    private final Set<BlockPos> archer = new HashSet<>();

    static HouseAllocation of(Blueprint plan) {
        return CACHE.computeIfAbsent(plan, HouseAllocation::new);
    }

    private HouseAllocation(Blueprint plan) {
        var table = plan.parts().stream().filter(p -> p.state().is(Blocks.FLETCHING_TABLE))
            .map(Blueprint.Part::offset).findFirst().orElse(null);
        if (table == null) return;
        var pairs = new ArrayList<Blueprint.Part>();
        var singles = new ArrayList<Blueprint.Part>();
        for (var chest : plan.chests()) {
            switch (chest.state().getValue(ChestBlock.TYPE)) {
                case LEFT -> pairs.add(chest);
                case SINGLE -> singles.add(chest);
                case RIGHT -> { }
            }
        }
        // Порядок пар в подвале одинаков для всех улучшений, даже когда рабочие столы переносятся.
        for (int i = 0; i < pairs.size() / 2; i++) {
            var chest = pairs.get(i);
            archer.add(chest.offset());
            archer.add(chest.offset().relative(ChestBlock.getConnectedDirection(chest.state())));
        }
        singles.sort(Comparator.comparingDouble(p -> p.offset().distSqr(table)));
        int count = (pairs.size() + singles.size()) / 2 - pairs.size() / 2;
        for (int i = 0; i < count; i++) archer.add(singles.get(i).offset());
    }

    boolean forArcher(BlockPos offset) { return archer.contains(offset); }

    static void orderBeds(List<BlockPos> beds, BlockPos bench, List<Blueprint.Part> parts) {
        if (beds.size() < 2) return;
        for (var part : parts) {
            if (!part.state().is(Blocks.FLETCHING_TABLE)) continue;
            BlockPos primary = beds.getFirst();
            BlockPos secondary = beds.get(1);
            double best = primary.distSqr(bench) + secondary.distSqr(part.offset());
            for (var first : beds) {
                for (var second : beds) {
                    if (first.equals(second)) continue;
                    double score = first.distSqr(bench) + second.distSqr(part.offset());
                    if (score >= best) continue;
                    best = score;
                    primary = first;
                    secondary = second;
                }
            }
            beds.remove(primary);
            beds.remove(secondary);
            beds.addFirst(secondary);
            beds.addFirst(primary);
            return;
        }
    }

    /// Проверяет, следует ли поменять назначение двух клеток при расположении рабочего блока в доме.
    /// @param first Первая проверяемая клетка.
    /// @param second Вторая проверяемая клетка.
    /// @param bench Рабочее место лесоруба.
    /// @param table Позиция рабочего блока по чертежу.
    /// @return true, если назначение нужно поменять.
    public static boolean swapNeeded(BlockPos first, BlockPos second, BlockPos bench, BlockPos table) {
        return first.distSqr(bench) + second.distSqr(table) > second.distSqr(bench) + first.distSqr(table);
    }
}
