package dev.livingvillages.forestry;

import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/// Исследует дерево перед рубкой и отличает естественный ствол от постройки.
public final class TreeSurvey {
    private static final int CROWN_SEARCH_LIMIT = 96;
    private final BlockPos base;
    private final Block trunk;
    private final boolean harvestLeaves;
    private final UUID clearingOwner;
    private final Territory area;
    private final Set<BlockPos> roots = new HashSet<>();
    private final List<BlockPos> logs = new ArrayList<>();
    private final List<BlockPos> crown = new ArrayList<>();
    private final Set<BlockPos> seen = new HashSet<>();
    private int nextLog;
    private int nextLeaf;
    private boolean invalid;

    /// Начинает исследование ствола, корней и кроны выбранного дерева.
    /// @param level Серверное измерение.
    /// @param base Основание исследуемого дерева.
    /// @param area Рабочая зона.
    public TreeSurvey(ServerLevel level, BlockPos base, Territory area) {
        this(level, base, area, true, null);
    }

    /// Начинает исследование ствола, корней и кроны выбранного дерева.
    /// @param level Серверное измерение.
    /// @param base Основание исследуемого дерева.
    /// @param area Рабочая зона.
    /// @param harvestLeaves true, если требуется исследовать крону целиком для рубки.
    /// @param clearingOwner Владелец разрешённой расчистки или null.
    public TreeSurvey(ServerLevel level, BlockPos base, Territory area, boolean harvestLeaves, UUID clearingOwner) {
        this.clearingOwner = clearingOwner;
        this.harvestLeaves = harvestLeaves;
        this.base = base;
        this.area = area;
        trunk = level.getBlockState(base).getBlock();
        roots.add(base);
        if (trunk == Blocks.DARK_OAK_LOG || trunk == Blocks.PALE_OAK_LOG
            || trunk == Blocks.JUNGLE_LOG || trunk == Blocks.SPRUCE_LOG) findSquare(level);
        seen.addAll(roots);
        logs.addAll(roots);
    }

    // Для расчистки участка требуем вертикальный ствол на почве и естественную крону.
    /// Проверяет наличие естественного ствола на грунте и связанной с ним кроны.
    /// @param level Серверное измерение.
    /// @param base Основание исследуемого дерева.
    /// @return true для подходящего стоящего дерева.
    public static boolean standingTree(ServerLevel level, BlockPos base) {
        var state = level.getBlockState(base);
        if (!state.is(BlockTags.LOGS) || !Groundwork.dirtLike(level.getBlockState(base.below()))) return false;
        var block = state.getBlock();
        int height = 0;
        for (; height < 48; height++) {
            var log = base.above(height);
            var part = level.getBlockState(log);
            if (!part.is(block) || part.getValueOrElse(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                    Direction.Axis.Y) != Direction.Axis.Y) break;
            if (height >= 2 && touchesCrown(level, log)) return true;
        }
        return height >= 2 && branchTouchesCrown(level, base, base.above(height - 1), block);
    }

    private static boolean touchesCrown(ServerLevel level, BlockPos log) {
        for (var direction : Direction.values()) {
            var neighbor = log.relative(direction);
            if (!level.isLoaded(neighbor)) continue;
            var leaf = level.getBlockState(neighbor);
            if (naturalLeaf(leaf) && leaf.getValueOrElse(LeavesBlock.DISTANCE, 7) == 1) return true;
        }
        return false;
    }

    private static boolean branchTouchesCrown(ServerLevel level, BlockPos base, BlockPos top, Block trunk) {
        var search = BreadthFirstSearch.search(top, (log, visited) -> crownNeighbors(level, base, log, trunk, visited),
            log -> log.getY() - base.getY() >= 2 && touchesCrown(level, log), CROWN_SEARCH_LIMIT);
        return search.goal().isPresent();
    }

    private static List<BlockPos> crownNeighbors(ServerLevel level, BlockPos base, BlockPos log, Block trunk,
            java.util.function.Predicate<BlockPos> visited) {
        var neighbors = new ArrayList<BlockPos>();
        for (var p : BlockPos.betweenClosed(log.offset(-1, 0, -1), log.offset(1, 1, 1))) {
            if (!level.isLoaded(p) || Math.abs(p.getX() - base.getX()) > 7 || Math.abs(p.getZ() - base.getZ()) > 7
                || p.getY() - base.getY() >= 48 || !level.getBlockState(p).is(trunk) || visited.test(p)) continue;
            neighbors.add(p.immutable());
        }
        return neighbors;
    }

    private void findSquare(ServerLevel level) {
        for (int x : new int[]{-1, 1}) {
            for (int z : new int[]{-1, 1}) {
                var rest = List.of(base.offset(x, 0, 0), base.offset(0, 0, z), base.offset(x, 0, z));
                if (rest.stream().allMatch(p -> accessible(level, p) && level.getBlockState(p).is(trunk)
                    && level.getBlockState(p.above()).is(trunk) && Groundwork.dirtLike(level.getBlockState(p.below())))) {
                    roots.addAll(rest);
                    return;
                }
            }
        }
    }

    private boolean accessible(ServerLevel level, BlockPos p) {
        return area.contains(p) && level.isLoaded(p) && Plots.of(level).allowsHarvest(p, clearingOwner);
    }

    private boolean otherTree(ServerLevel level, BlockPos p) {
        if (roots.contains(p.atY(base.getY()))) return false;
        BlockPos q = p;
        while (q.getY() >= base.getY() - 3 && level.getBlockState(q.below()).is(trunk)) q = q.below();
        return Groundwork.dirtLike(level.getBlockState(q.below()));
    }

    private void branches(ServerLevel level, BlockPos log) {
        for (BlockPos cursor : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
            if (cursor.getY() <= base.getY() || cursor.getY() - base.getY() > 48
                || seen.contains(cursor)) continue;
            if (!level.isLoaded(cursor)) {
                invalid = true;
                return;
            }
            if (!level.getBlockState(cursor).is(trunk)) continue;
            if (!accessible(level, cursor) || Math.abs(cursor.getX() - base.getX()) > 7
                || Math.abs(cursor.getZ() - base.getZ()) > 7) {
                invalid = true;
                return;
            }
            BlockPos pos = cursor.immutable();
            if (!otherTree(level, pos) && seen.add(pos)) logs.add(pos);
        }
    }

    private void leaves(ServerLevel level, BlockPos source, int distance) {
        if (distance >= 6) return;
        for (Direction direction : Direction.values()) {
            var p = source.relative(direction);
            if (seen.contains(p) || !accessible(level, p)) continue;
            var state = level.getBlockState(p);
            if (!naturalLeaf(state)) continue;
            // Расстояние до ближайшего ствола не должно уменьшаться при обходе кроны.
            int depth = state.getValueOrElse(LeavesBlock.DISTANCE, 7);
            if (depth == distance + 1 && seen.add(p)) crown.add(p);
        }
    }

    /// Проверяет, относится ли листва к естественно опадающей кроне.
    /// @param state Состояние блока.
    /// @return true для блока листвы без признака постоянства.
    public static boolean naturalLeaf(BlockState state) {
        return state.is(BlockTags.LEAVES) && !state.getValueOrElse(LeavesBlock.PERSISTENT, true);
    }

    /// Обрабатывает до восьми позиций исследования за вызов.
    /// @param level Серверное измерение.
    /// @return true, если обход закончился или дерево признано непригодным.
    public boolean step(ServerLevel level) {
        for (int n = 0; n < 8; n++) {
            if (logs.size() > 384 || crown.size() > 1536) {
                invalid = true;
                return true;
            }
            if (nextLog < logs.size()) {
                var log = logs.get(nextLog++);
                if (!accessible(level, log) || !level.getBlockState(log).is(trunk)) {
                    invalid = true;
                    return true;
                }
                branches(level, log);
                if (harvestLeaves || crown.isEmpty()) leaves(level, log, 0);
            } else if (harvestLeaves && nextLeaf < crown.size()) {
                var leaf = crown.get(nextLeaf++);
                if (accessible(level, leaf)) leaves(level, leaf, level.getBlockState(leaf).getValueOrElse(LeavesBlock.DISTANCE, 7));
            } else return true;
        }
        return false;
    }

    /// Проверяет, учтено ли бревно в исследуемом дереве.
    /// @param obstruction Положение проверяемого бревна.
    /// @return true, если бревно входит в список ствола и ветвей.
    public boolean includes(BlockPos obstruction) {
        return logs.contains(obstruction);
    }

    /// Проверяет все найденные брёвна по переданному ограничению.
    /// @param bounds Проверка допустимости позиции бревна.
    /// @return true, если ни одно бревно не выходит за границы.
    public boolean within(java.util.function.Predicate<BlockPos> bounds) {
        return logs.stream().allMatch(bounds);
    }

    /// Резервирует корни и записывает порядок рубки при валидном исследовании.
    /// @param level Серверное измерение.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если дерево успешно закреплено для рубки.
    public boolean reserve(ServerLevel level, UUID owner, CompoundTag data) {
        if (invalid || crown.isEmpty()) return false;
        var plots = Plots.of(level);
        long now = level.getGameTime();
        for (var root : roots) {
            if (!plots.claim(owner, root, now)) {
                plots.release(owner);
                return false;
            }
        }
        logs.sort(Comparator.comparingInt((BlockPos p) -> p.getY()).thenComparingLong(p -> p.asLong()));
        long[] positions = new long[logs.size() + (harvestLeaves ? crown.size() : 0)];
        int i = 0;
        for (var p : logs) positions[i++] = p.asLong();
        if (harvestLeaves) for (var p : crown) positions[i++] = p.asLong();
        data.putInt("logs", logs.size());
        data.putInt("roots", roots.size());
        data.putString("trunk", BuiltInRegistries.BLOCK.getKey(trunk).toString());
        data.putLongArray("tree", positions);
        data.putInt("cut", 0);
        data.putLong("started", now);
        data.putString("task", "cut");
        return true;
    }
}
