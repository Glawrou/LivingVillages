package dev.livingvillages.site;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.safety.FireResponse;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/// Подготавливает ровное основание из грунта, добытого на том же участке.
public final class Groundwork {
    private static final int MAX_EDITS = 96;
    private final List<BlockPos> trees = new ArrayList<>();
    private final List<BlockPos> cuts = new ArrayList<>();
    private BlockPos plantingSpot;
    private final List<BlockPos> fills = new ArrayList<>();

    /// Проверяет, можно ли использовать блок как обычный грунт.
    /// @param state Состояние проверяемого блока.
    /// @return true для земли или дёрна.
    public static boolean soil(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK);
    }

    /// Проверяет принадлежность блока к грунтам.
    /// @param state Состояние проверяемого блока.
    /// @return true для обычной земли, дёрна и блоков из тега грунта.
    public static boolean dirtLike(BlockState state) {
        return soil(state) || state.is(BlockTags.DIRT);
    }

    /// Проверяет пригодность площадки без поворота и достаточность грунта.
    /// @param level Серверное измерение.
    /// @param plot Начало участка в блоках мира.
    /// @param bench Позиция рабочего блока лесоруба.
    /// @param available Доступное количество блоков грунта.
    /// @return План работ или null при непригодной площадке либо недостатке грунта.
    public static Groundwork inspect(ServerLevel level, BlockPos plot, BlockPos bench, int available) {
        return inspect(level, new PlotLayout(plot, 0), bench, available);
    }

    static Groundwork inspect(ServerLevel level, PlotLayout layout, BlockPos bench, int available) {
        var plan = survey(level, layout, bench);
        return plan != null && plan.shortage(available) == 0 ? plan : null;
    }

    static boolean sand(BlockState state) {
        return state.is(Blocks.SAND) || state.is(Blocks.RED_SAND);
    }

    static Groundwork survey(ServerLevel level, PlotLayout layout, BlockPos bench) {
        var plan = new Groundwork();
        var station = layout.bench();
        for (int x = 0; x < PlotLayout.SIZE; x++) {
            for (int z = -1; z < PlotLayout.SIZE + PlotLayout.CELL; z++) {
                var p = layout.at(x, 0, z);
                if (!plan.column(level, p, bench, p.equals(station)) || plan.cost() > MAX_EDITS)
                    return null;
            }
        }
        if (FireResponse.nearLava(level, layout.bench())) return null;
        return plan;
    }

    /// Ищет поверхность под стволом, если карта высот указывает на древесину.
    /// @param level Серверное измерение.
    /// @param column Столбец, для которого нужна высота поверхности.
    /// @param source Позиция исходного верстака.
    /// @return Положение ног над опорой в координатах мира.
    public static BlockPos ground(ServerLevel level, BlockPos column, BlockPos source) {
        var pos = TerrainSurface.above(level, column.getX(), column.getZ());
        if (pos.below().equals(source)) return source;
        if (!level.getBlockState(pos.below()).is(BlockTags.LOGS)) return pos;
        for (int i = 0; i < 48 && !level.isOutsideBuildHeight(pos.below()); i++) {
            var state = level.getBlockState(pos.below());
            if (!state.is(BlockTags.LOGS) && !state.isAir() && !TreeSurvey.naturalLeaf(state)) break;
            pos = pos.below();
        }
        return pos;
    }

    private boolean column(ServerLevel level, BlockPos p, BlockPos bench, boolean station) {
        if (p.getX() == bench.getX() && p.getZ() == bench.getZ()) {
            var floor = level.getBlockState(bench.below());
            return p.equals(bench) && floor.isSolidRender() && (!station || !sand(floor))
                && SiteClearance.vegetation(level.getBlockState(bench.above()));
        }
        var floor = p.below();
        var below = level.getBlockState(floor);
        if (below.is(Blocks.WATER)) {
            if (!SiteClearance.vegetation(level.getBlockState(p))
                || !SiteClearance.vegetation(level.getBlockState(p.above()))) return false;
            fills.add(floor);
            return true;
        }
        // Сначала определяем фактическую опору, затем проверяем пространство над ней.
        int delta = 0;
        while (delta < 2 && soil(level.getBlockState(p.above(delta)))) delta++;
        while (delta > -2) {
            var state = level.getBlockState(floor.above(delta));
            if (!state.is(BlockTags.LOGS) && !SiteClearance.vegetation(state)) break;
            delta--;
        }
        var surface = p.above(delta);
        var support = level.getBlockState(surface.below());
        if (!support.isSolidRender() || !support.getFluidState().isEmpty()
            || support.is(BlockTags.LOGS) || support.is(BlockTags.LEAVES)) return false;
        if (level.getBlockState(surface).is(BlockTags.LOGS)) {
            if (!TreeSurvey.standingTree(level, surface)) return false;
            trees.add(surface);
        } else {
            for (int dy = delta; dy <= Math.max(1, delta); dy++)
                if (!SiteClearance.vegetation(level.getBlockState(p.above(dy)))) return false;
        }
        if (delta > 0 && (station || !below.isSolidRender() || below.is(BlockTags.LOGS))) return false;
        for (int dy = delta - 1; dy >= 0; dy--) cuts.add(p.above(dy));
        for (int dy = delta; dy < 0; dy++) fills.add(p.above(dy));
        if (station && delta == 0 && sand(below)) fills.add(floor);
        return true;
    }

    private void orderFromShore(ServerLevel level, BlockPos bench) {
        if (fills.size() < 2) return;
        fills.sort(java.util.Comparator.comparingInt(p -> p.distManhattan(bench)));
        var pending = new java.util.LinkedHashSet<>(fills);
        fills.clear();
        while (!pending.isEmpty()) {
            var edge = new ArrayList<BlockPos>();
            for (var p : pending) {
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var neighbor = p.relative(side);
                    if (pending.contains(neighbor) || !level.isLoaded(neighbor)) continue;
                    if (fills.contains(neighbor) || Access.stand(level, neighbor.above())) {
                        edge.add(p);
                        break;
                    }
                }
            }
            if (edge.isEmpty()) {
                fills.addAll(pending);
                break;
            }
            pending.removeAll(edge);
            fills.addAll(edge);
        }
    }

    int shortage(int available) {
        return Math.max(0, fills.size() - cuts.size() - available);
    }

    void protectSeed(BlockPos seed) {
        if (plantingSpot == null) plantingSpot = seed;
    }

    void prepareSeed(ServerLevel level, BlockPos seed, int width) {
        protectSeed(seed);
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                var ground = seed.offset(x, -1, z);
                var state = level.getBlockState(ground);
                if (sand(state) || state.is(Blocks.WATER)) fills.add(ground);
            }
        }
    }

    int effort() {
        return cost() + trees.size() * 6;
    }

    boolean queueTrees(CompoundTag data, PlotLayout lot, Wood wood) {
        if (trees.isEmpty()) return false;
        PlotClearing.queue(data, lot, wood, trees.stream().mapToLong(BlockPos::asLong).toArray());
        return true;
    }

    void addTrees(List<BlockPos> nearby) {
        for (var root : nearby) if (!trees.contains(root)) trees.add(root);
    }

    List<BlockPos> trees() { return List.copyOf(trees); }

    /// Считает число клеток грунта, которые требуется убрать или заполнить.
    /// @return Число запланированных операций.
    public int cost() {
        return cuts.size() + fills.size();
    }

    /// Записывает очередь выравнивания в состояние жителя в порядке выполнения.
    /// @param level Серверное измерение.
    /// @param bench Позиция рабочего блока лесоруба.
    /// @param data Состояние жителя.
    public void save(ServerLevel level, BlockPos bench, CompoundTag data) {
        if (cost() == 0) return;
        cuts.sort(java.util.Comparator.comparingInt((BlockPos pos) -> pos.getY()).reversed());
        orderFromShore(level, bench);
        fills.sort(java.util.Comparator.comparingInt((BlockPos pos) -> pos.getY()));
        if (plantingSpot != null) data.putLong("gradeSeed", plantingSpot.asLong());
        var jobs = new long[cost()];
        int index = 0;
        for (var pos : cuts) jobs[index++] = pos.asLong();
        for (var pos : fills) jobs[index++] = pos.asLong();
        data.putLongArray("grade", jobs);
        data.putInt("cutCount", cuts.size());
        data.putInt("earthIndex", 0);
        data.putString("task", "grade");
    }

    /// Выполняет очередной шаг выравнивания с проверкой владельца, препятствий и запаса грунта.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @param ticks Число игровых тактов, выделенных на работу.
    public static void advance(Villager worker, ServerLevel level, CompoundTag data, long ticks) {
        long[] jobs = data.getLongArray("grade").orElseThrow();
        int index = data.getIntOr("earthIndex", 0);
        var pos = BlockPos.of(jobs[index]);
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        boolean cutting = index < data.getIntOr("cutCount", 0);
        if (!level.isLoaded(pos) || !Plots.of(level).owns(worker.getUUID(), plot)) return;
        var state = level.getBlockState(pos);
        if (cutting ? state.isAir() : soil(state)) {
            next(data, index, jobs.length);
            return;
        }
        if (cutting ? !soil(state) : !(SiteClearance.vegetation(state) || state.is(Blocks.WATER) || sand(state))) {
            data.putString("blocked", "terrain");
            return;
        }
        var area = Territory.around(plot);
        if (!cutting && !PlotLayout.of(data).contains(pos) && !Plots.of(level).plantingSpace(pos)) {
            next(data, index, jobs.length);
            return;
        }
        if (!cutting && TreeSurvey.naturalLeaf(state)) {
            if (data.getBooleanOr("replay", false) || area.approachBlock(worker, plot, pos))
                SiteClearance.removeVegetation(worker, data, pos, state);
            return;
        }
        if (!cutting && DirtGathering.needed(worker, level, data, jobs.length - index)) {
            DirtGathering.advance(worker, level, data, area, ticks);
            return;
        }
        var standBy = cutting ? pos : pos.above();
        if (!data.getBooleanOr("replay", false) && !DryRoute.approach(worker, level, area, standBy)) {
            if (!cutting && worker.tickCount % 40 == 0 && worker.getNavigation().isDone()
                && DryRoute.to(worker, level, area, standBy) == null) {
                // Подсыпаем от доступного берега, затем возвращаемся к дальним клеткам.
                System.arraycopy(jobs, index + 1, jobs, index, jobs.length - index - 1);
                jobs[jobs.length - 1] = pos.asLong();
                data.putLongArray("grade", jobs);
                data.remove("earthTime");
                data.putString("blocked", "no dry approach");
            }
            return;
        }
        int flags = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;
        if (cutting) {
            var removal = new BlockRemoval(worker, data, pos, state);
            if (!removal.ready("earthTime", ticks, removal.duration(net.minecraft.world.item.ItemStack.EMPTY))) return;
            var result = removal.excavate(worker.getInventory(), flags);
            if (result == BlockRemoval.Result.FULL) data.putString("blocked", "full");
            if (result == BlockRemoval.Result.REMOVED) next(data, index, jobs.length);
            return;
        }
        var stock = new Stock(worker.getInventory());
        if (!stock.take(Blocks.DIRT, 1)) {
            data.putString("blocked", "dirt");
            return;
        }
        if (sand(state) && !stock.add(Block.getDrops(state, level, pos, null))) {
            data.putString("blocked", "full");
            return;
        }
        if (stock.commit(() -> level.getBlockState(pos) == state
            && BlockPlacement.place(worker, data, pos, Blocks.DIRT.defaultBlockState(), flags, ticks))) {
            next(data, index, jobs.length);
        }
    }

    private static void next(CompoundTag data, int index, int length) {
        data.remove("earthTime");
        data.remove("blocked");
        if (index + 1 < length) data.putInt("earthIndex", index + 1);
        else {
            data.remove("grade");
            data.remove("gradeSeed");
            DirtGathering.finish(data);
            data.remove("cutCount");
            data.remove("earthIndex");
            data.putString("task", "idle");
        }
    }
}
