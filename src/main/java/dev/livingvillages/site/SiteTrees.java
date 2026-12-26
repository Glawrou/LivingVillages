package dev.livingvillages.site;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.math.geometry.bounds.Bounds2Int;
import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.math.vector.Vector2Int;
import dev.livingvillages.village.Plots;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;

/// Ищет естественные стволы на площадке и прослеживает нависшее бревно до его корня.
public final class SiteTrees {
    private static final int MARGIN = 5;
    private static final int TRACE_LIMIT = 384;

    /// Собирает корни деревьев, подходящих для расчистки площадки.
    /// @param level Серверное измерение.
    /// @param bounds Допустимые границы расчистки.
    /// @param center Центр поиска в блоках мира.
    /// @param owner Идентификатор жителя, которому разрешена работа.
    /// @return Позиции корней деревьев в координатах мира.
    public static java.util.List<BlockPos> roots(ServerLevel level, Bounds2Int bounds, BlockPos center, UUID owner) {
        var result = new java.util.ArrayList<BlockPos>();
        var plots = Plots.of(level);
        var search = bounds.expand(MARGIN);
        for (int z = search.min().y(); z < search.max().y(); z++) {
            for (int x = search.min().x(); x < search.max().x(); x++) {
                var column = new BlockPos(x, center.getY(), z);
                if (!level.isLoaded(column) || !plots.allowsHarvest(column, owner)) continue;
                var ground = Groundwork.ground(level, column, center);
                if (TreeSurvey.standingTree(level, ground)) result.add(ground);
            }
        }
        return result;
    }

    /// Проверяет происхождение бревна, границы работы и право на расчистку.
    /// @param level Серверное измерение.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @param area Рабочая зона, ограничивающая подход.
    /// @param bounds Допустимые границы расчистки.
    /// @param owner Идентификатор жителя, которому разрешена работа.
    /// @return true, если бревно допускается убрать.
    public static boolean clearableLog(ServerLevel level, BlockPos pos, Territory area, Bounds2Int bounds, UUID owner) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS)
            || !Plots.of(level).allowsHarvest(pos, owner)) return false;
        var root = trace(level, owner, area, pos, new HashSet<>(), bounds.expand(MARGIN));
        return root != null;
    }

    /// Находит разрешённый корень дерева под указанным бревном.
    /// @param level Серверное измерение.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @param area Рабочая зона, ограничивающая подход.
    /// @param owner Идентификатор жителя, которому разрешена работа.
    /// @return Позиция корня или null, если дерево не относится к расчистке.
    public static BlockPos rootAt(ServerLevel level, BlockPos pos, Territory area, UUID owner) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS)
            || !Plots.of(level).allowsHarvest(pos, owner)) return null;
        return trace(level, owner, area, pos, new HashSet<>(), PlotLayout.squareFootprint(pos.offset(-9, 0, -9), 19));
    }

    static boolean queueNearest(Villager worker, ServerLevel level, CompoundTag data, PlotLayout lot) {
        var bounds = lot.footprint();
        var roots = roots(level, bounds, lot.origin(), worker.getUUID());
        if (!roots.isEmpty()) {
            PlotClearing.queue(data, lot, Wood.of(data), roots.stream().mapToLong(BlockPos::asLong).toArray());
            return true;
        }
        var search = bounds.expand(MARGIN);
        var checked = new HashSet<BlockPos>();
        for (var part : Blueprint.series(data).at(1).footprint()) {
            var pos = lot.origin().offset(part.offset());
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS) || checked.contains(pos)) continue;
            var root = trace(level, worker.getUUID(), Territory.around(lot.origin()), pos, checked, search);
            if (root != null) {
                var job = PlotClearing.queue(data, lot, Wood.of(data), new long[]{root.asLong()});
                job.putLong("branch", pos.asLong());
                return true;
            }
            if (checked.size() >= TRACE_LIMIT) break;
        }
        return false;
    }

    private static BlockPos trace(ServerLevel level, UUID owner, Territory area, BlockPos start,
                                  HashSet<BlockPos> checked, Bounds2Int bounds) {
        var trunk = level.getBlockState(start).getBlock();
        var plots = Plots.of(level);
        int remaining = Math.max(0, TRACE_LIMIT - 1 - checked.size() + (checked.contains(start) ? 1 : 0));
        var search = BreadthFirstSearch.search(start,
            (log, visited) -> lowerLogs(log, area, pos -> !checked.contains(pos) && !visited.test(pos)
                && level.isLoaded(pos) && level.getBlockState(pos).is(trunk) && plots.allowsHarvest(pos, owner)),
            log -> bounds.contains(new Vector2Int(log.getX(), log.getZ())) && TreeSurvey.standingTree(level, log),
            remaining);
        checked.addAll(search.nodes());
        return search.goal().orElse(null);
    }

    private static List<BlockPos> lowerLogs(BlockPos log, Territory area, Predicate<BlockPos> allowed) {
        var result = new ArrayList<BlockPos>();
        for (var pos : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 0, 1))) {
            if (area.contains(pos) && allowed.test(pos)) result.add(pos.immutable());
        }
        return result;
    }
}
