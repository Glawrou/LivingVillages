package dev.livingvillages.forestry;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Economy;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.safety.FireResponse;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/// Управляет поиском, рубкой и повторной посадкой деревьев лесорубом.
public final class Forestry implements Economy {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final Territory area;
    private final Wood wood;
    private final Plots plots;
    private final UUID clearingOwner;
    private final UUID leaseOwner;
    private final Container destination;
    private final Predicate<BlockPos> workBounds;

    /// Связывает лесные работы с жителем, его участком, породой дерева и хранилищем.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public Forestry(Villager worker, ServerLevel level, CompoundTag data) {
        this(worker, level, data, Territory.around(PlotLayout.of(data).origin()), Wood.of(data));
    }

    /// Связывает лесные работы с жителем, его участком, породой дерева и хранилищем.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param area Рабочая зона.
    /// @param wood Семейство древесины.
    public Forestry(Villager worker, ServerLevel level, CompoundTag data, Territory area, Wood wood) {
        this(worker, level, data, area, wood,
            data.contains("clearing") && data.contains("plot") && data.getIntOr("tier", 0) == 0
                && !data.contains("building") ? worker.getUUID() : null, worker.getInventory());
    }

    /// Связывает лесные работы с жителем, его участком, породой дерева и хранилищем.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param area Рабочая зона.
    /// @param wood Семейство древесины.
    /// @param clearingOwner Владелец разрешённой расчистки или null.
    /// @param destination Контейнер для добытых материалов.
    public Forestry(Villager worker, ServerLevel level, CompoundTag data, Territory area, Wood wood,
            UUID clearingOwner, Container destination) {
        this(worker, level, data, area, wood, clearingOwner, destination, worker.getUUID());
    }

    Forestry(Villager worker, ServerLevel level, CompoundTag data, Territory area, Wood wood,
            UUID clearingOwner, Container destination, UUID leaseOwner) {
        this(worker, level, data, area, wood, clearingOwner, destination, leaseOwner, pos -> true);
    }

    /// Связывает лесные работы с жителем, его участком, породой дерева и хранилищем.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param area Рабочая зона.
    /// @param wood Семейство древесины.
    /// @param clearingOwner Владелец разрешённой расчистки или null.
    /// @param destination Контейнер для добытых материалов.
    /// @param leaseOwner Владелец временных прав на рубку.
    /// @param workBounds Дополнительная проверка границ лесных работ.
    public Forestry(Villager worker, ServerLevel level, CompoundTag data, Territory area, Wood wood,
            UUID clearingOwner, Container destination, UUID leaseOwner, Predicate<BlockPos> workBounds) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        this.area = area;
        this.wood = wood;
        plots = Plots.of(level);
        this.clearingOwner = clearingOwner;
        this.destination = destination;
        this.leaseOwner = leaseOwner;
        this.workBounds = workBounds;
    }

    private boolean accessible(BlockPos p) {
        return workBounds.test(p) && area.contains(p) && level.hasChunkAt(p) && plots.allowsHarvest(p, clearingOwner);
    }

    private boolean claim(BlockPos p) {
        return plots.claim(leaseOwner, p, level.getGameTime());
    }

    private boolean needsLeaves() {
        return Equipment.canShear(data)
            && worker.getInventory().countItem(wood.block("leaves").asItem()) < data.getIntOr("leafDemand", 0);
    }

    private void scan() {
        var search = new TreeSearch(area, worker.blockPosition(), data);
        for (int i = 0; i < 12; i++) {
            var column = search.next();
            if (column == null) {
                TreeSearch.reset(data);
                startPlanting();
                return;
            }
            int x = column.getX(), z = column.getZ();
            if (!level.hasChunkAt(x, z)) continue;
            var top = TerrainSurface.above(level, x, z).below();
            if (level.getBlockState(top).is(Blocks.SNOW)) top = top.below();
            if (!accessible(top) || !level.getBlockState(top).is(BlockTags.LOGS)) continue;
            var base = top;
            while (top.getY() - base.getY() < 48 && level.getBlockState(base.below()).is(BlockTags.LOGS)) base = base.below();
            var ground = level.getBlockState(base.below());
            if (top.getY() - base.getY() < 2 || (!ground.is(BlockTags.DIRT) && !ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT)
                && !ground.is(Blocks.MANGROVE_ROOTS) && !ground.is(Blocks.MUDDY_MANGROVE_ROOTS))) continue;
            if (!claim(base)) continue;
            plots.survey(worker.getUUID(), new TreeSurvey(level, base, area, needsLeaves(), null));
            break;
        }
        search.save(data);
    }

    private void startPlanting() {
        int missing = wood.width() * wood.width() - worker.getInventory().countItem(wood.seed().asItem());
        if (missing > 0) {
            var bag = new Stock(worker.getInventory());
            if (bag.add(List.of(new ItemStack(wood.seed(), missing)))) bag.commit();
        }
        data.putBoolean("plant", true);
    }

    /// Проверяет сохранённый прогресс рубки ствола.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если в выбранном дереве остались брёвна.
    public static boolean unfinishedTrunk(CompoundTag data) {
        return data.contains("tree") && data.getIntOr("cut", 0) < data.getIntOr("logs", 0);
    }

    private boolean claimRoots(long[] tree) {
        int count = Math.min(data.getIntOr("roots", 1), tree.length);
        for (int i = 0; i < count; i++) if (!claim(BlockPos.of(tree[i]))) return false;
        return true;
    }

    private void findTree() {
        UUID owner = worker.getUUID();
        var survey = plots.survey(owner);
        if (survey == null) {
            scan();
            return;
        }
        if (!survey.step(level)) return;
        plots.finishSurvey(owner);
        if (!survey.reserve(level, owner, data)) plots.release(owner);
    }

    /// Завершает текущую задачу рубки и освобождает рабочее состояние.
    /// @param plant true, если требуется запланировать посадку.
    public void clearTree(boolean plant) {
        plots.release(leaseOwner);
        if (plant) TreeSearch.reset(data);
        data.remove("tree");
        data.remove("selectedLeaf");
        TreeApproach.reset(data);
        data.remove("passage");
        data.remove("passageTime");
        data.remove("approachTicks");
        data.remove("roots");
        data.remove("progress");
        data.putBoolean("plant", plant);
        data.putString("task", "idle");
    }

    /// Применяет рабочее время к текущему блоку дерева.
    /// @param workTicks доступные рабочие тики с учётом эффективности в сотых долях тика
    /// @return истина, если изменён блок или завершена посадка
    @Override
    public boolean advance(long workTicks) {
        Activity.set(data, "planting");
        if (data.getBooleanOr("plant", false) && plant(workTicks)) return true;
        Activity.set(data, "searching_trees");
        if (!data.contains("tree")) findTree();
        if (!data.contains("tree")) return false;
        return harvest(workTicks, true);
    }

    /// Продолжает рубку выбранного дерева по сохранённому курсору.
    /// @param workTicks Доступный прогресс работы в сотых долях игрового такта.
    /// @param replant true для посадки после рубки.
    /// @return true, если снят очередной блок дерева или прохода к нему.
    public boolean harvest(long workTicks, boolean replant) {
        long[] tree = data.getLongArray("tree").orElseThrow();
        int index = data.getIntOr("cut", 0);
        if (index >= tree.length) {
            clearTree(replant);
            return false;
        }
        boolean leaves = index >= data.getIntOr("logs", tree.length);
        Activity.set(data, "walking");
        if (leaves) {
            if (!needsLeaves()) {
                clearTree(replant);
                return false;
            }
            if (data.getIntOr("selectedLeaf", -1) != index) {
                int nearest = -1;
                double distance = Double.MAX_VALUE;
                for (int i = index; i < tree.length; i++) {
                    var leaf = BlockPos.of(tree[i]);
                    double d = leaf.distToCenterSqr(worker.position());
                    if (d >= distance || !level.isLoaded(leaf)) continue;
                    var state = level.getBlockState(leaf);
                    if (!state.is(wood.block("leaves")) || !TreeSurvey.naturalLeaf(state)) continue;
                    nearest = i;
                    distance = d;
                }
                if (nearest < 0) {
                    clearTree(replant);
                    return false;
                }
                long swap = tree[index];
                tree[index] = tree[nearest];
                tree[nearest] = swap;
                data.putLongArray("tree", tree);
                data.putInt("selectedLeaf", index);
            }
        }
        var pos = BlockPos.of(tree[index]);
        String unavailable = !accessible(pos) ? "target_unavailable"
            : !claimRoots(tree) || !claim(pos) ? "tree_reserved"
            : data.getIntOr("approachTicks", 0) > 1200 ? "approach_timeout" : null;
        if (unavailable != null) {
            ResidentDiagnostics.issue(worker, level, "forestry", pos, unavailable, "");
            clearTree(false);
            return false;
        }
        var state = level.getBlockState(pos);
        boolean log = state.is(BlockTags.LOGS);
        boolean expectedLog = index < data.getIntOr("logs", tree.length);
        if (log != expectedLog || (log && data.contains("trunk")
            && !data.getStringOr("trunk", "").equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(state.getBlock()).toString())) || (!log && !TreeSurvey.naturalLeaf(state))) {
            data.putInt("cut", index + 1);
            return false;
        }
        boolean base = log && index < data.getIntOr("roots", 1);
        if (log && !data.getBooleanOr("replay", false)) {
            var approach = new TreeApproach(area, level, worker, this::accessible);
            if (base && approach.beside(pos)) {
                worker.getNavigation().stop();
            } else if (base || !area.inReach(worker, pos, 3)) {
                data.putInt("approachTicks", data.getIntOr("approachTicks", 0) + 1);
                var leaf = approach.advance(pos, base, data);
                if (leaf != null && claim(leaf)) {
                    worker.getNavigation().stop();
                    if (data.getLongOr("passage", Long.MIN_VALUE) != leaf.asLong()) {
                        data.putLong("passage", leaf.asLong());
                        data.remove("passageTime");
                    }
                    data.remove("treeRouteUntil");
                    return cut(leaf, level.getBlockState(leaf), workTicks, true);
                }
                return false;
            }
        }
        if (!base && !area.approach(worker, pos, 1)) {
            data.putInt("approachTicks", data.getIntOr("approachTicks", 0) + 1);
            return false;
        }
        data.remove("approachTicks");
        return cut(pos, state, workTicks, false);
    }

    private boolean cut(BlockPos pos, net.minecraft.world.level.block.state.BlockState state, long workTicks, boolean passage) {
        boolean log = state.is(BlockTags.LOGS);
        String timer = passage ? "passageTime" : "progress";
        boolean shear = !log && state.is(wood.block("leaves")) && needsLeaves();
        var tool = shear ? new ItemStack(net.minecraft.world.item.Items.SHEARS) : Equipment.axe(data);
        var removal = new BlockRemoval(worker, data, pos, state);
        if (log || shear || passage) {
            Activity.set(data, passage ? "clearing_leaves" : shear ? "shearing" : "chopping");
            WorkDisplay.show(worker, tool);
            if (!data.getBooleanOr("replay", false) && worker.tickCount % 4 == 0) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            if (!removal.ready(timer, workTicks, removal.duration(tool))) return false;
        } else WorkAction.look(worker, data, pos);
        var result = removal.collect(destination, Block.getDrops(state, level, pos, null, worker, tool),
            Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        if (result == BlockRemoval.Result.FULL) {
            data.putBoolean("full", true);
            ResidentDiagnostics.issue(worker, level, "forestry", pos, "inventory_full", "");
        }
        if (result != BlockRemoval.Result.REMOVED) return false;
        ResidentDiagnostics.resolved(worker, level, "forestry", pos);
        if (log) LeafHarvest.of(level).felled(level, pos, worker.getUUID());
        if (passage) {
            TreeApproach.reset(data);
            data.remove("passage");
            data.remove("approachTicks");
        } else data.putInt("cut", data.getIntOr("cut", 0) + 1);
        data.remove(timer);
        return true;
    }

    private long[] plantOrder() {
        return plantOrder(PlotLayout.of(data), area, wood);
    }

    /// Упорядочивает столбцы для проверки мест посадки.
    /// @param layout План хозяйства с началом и поворотом.
    /// @param area Рабочая зона.
    /// @param wood Семейство древесины.
    /// @return Упакованные координаты столбцов в порядке обхода.
    public static long[] plantOrder(PlotLayout layout, Territory area, Wood wood) {
        var center = layout.at(4, 0, 4);
        List<BlockPos> columns = new ArrayList<>();
        for (int x = area.x() + 5; x + wood.width() <= area.x() + 43; x += 5) {
            for (int z = area.z() + 5; z + wood.width() <= area.z() + 43; z += 5) {
                columns.add(new BlockPos(x, center.getY(), z));
            }
        }
        columns.sort(Comparator.comparingDouble(center::distSqr));
        return columns.stream().mapToLong(BlockPos::asLong).toArray();
    }

    private boolean plant(long ticks) {
        int width = wood.width();
        if (worker.getInventory().countItem(wood.seed().asItem()) < width * width) {
            data.remove("plant");
            return false;
        }
        long[] order = data.getLongArray("plantOrder").orElseGet(this::plantOrder);
        if (!data.contains("plantOrder")) data.putLongArray("plantOrder", order);
        int index = data.getIntOr("plantIndex", 0);
        var pos = data.contains("plantPos") ? BlockPos.of(data.getLongOr("plantPos", 0)) : null;
        if (pos == null) {
            if (index >= order.length) {
                data.putInt("plantIndex", 0);
                data.remove("plant");
                return false;
            }
            var column = BlockPos.of(order[index]);
            data.putInt("plantIndex", index + 1);
            if (!level.hasChunkAt(column)) return true;
            pos = TerrainSurface.above(level, column.getX(), column.getZ());
            if (level.getBlockState(pos.below()).is(Blocks.SNOW)) pos = pos.below();
        }
        var seed = wood.seed().defaultBlockState();
        List<BlockPos> cells = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                var p = pos.offset(x, 0, z);
                if (!area.contains(p.offset(-5, 0, -5)) || !area.contains(p.offset(5, 0, 5))
                    || !plots.plantingSpace(p)
                    || ((!data.contains("plantPos") || worker.tickCount % 20 == 0) && FireResponse.nearLava(level, p))
                    || !TerrainSurface.replaceable(level, p) || !seed.canSurvive(level, p) || !claim(p)) {
                    data.remove("plantPos");
                    plots.release(worker.getUUID());
                    return true;
                }
                cells.add(p);
            }
        }
        if (!data.contains("plantPos")) data.putLong("plantStart", level.getGameTime());
        if (level.getGameTime() - data.getLongOr("plantStart", level.getGameTime()) > 900) {
            data.remove("plantPos");
            plots.release(worker.getUUID());
            return true;
        }
        data.putLong("plantPos", pos.asLong());
        if (!area.approach(worker, pos, 1)) return true;
        Stock bag = new Stock(worker.getInventory());
        if (bag.take(wood.seed(), cells.size()) && bag.commit(() ->
            BlockPlacement.place(worker, data, cells, seed, Block.UPDATE_ALL, ticks))) {
            Seedlings.plant(data, pos);
            data.putInt("plantIndex", 0);
            data.remove("plant");
            data.remove("plantPos");
            plots.release(worker.getUUID());
        }
        return true;
    }
}
