package dev.livingvillages.resident.action;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.forestry.TreeSurvey;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.routine.GroundItems;
import dev.livingvillages.site.SiteTrees;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/// Ведёт отдельную команду работы с блоками или предметами до успеха, отказа или истечения срока.
public final class ResidentWork extends ResidentTask {
    /// Виды работы, которые можно назначить жителю явной командой.
    public enum Kind {
        /// Снятие блока.
        BREAK,
        /// Подбор предмета.
        PICKUP,
        /// Рубка дерева.
        TREE,
        /// Установка блока.
        PLACE,
        /// Снятие грунта для подсыпки.
        CUT_SOIL
    }

    private static final int SEARCH_RADIUS = 8;
    private final Kind kind;
    private final Block type;
    private final BlockPos target;
    private final CompoundTag progress = new CompoundTag();
    private final UUID treeLease;
    private final Predicate<BlockPos> workBounds;
    private BlockState expected;
    private TreeSurvey survey;
    private BlockPos root;

    ResidentWork(Kind kind, BlockPos target, Block type) {
        this(kind, target, type, pos -> true);
    }

    ResidentWork(BlockPos target, BlockState expected, Predicate<BlockPos> bounds) {
        this(Kind.BREAK, target, expected.getBlock(), bounds);
        this.expected = expected;
    }

    ResidentWork(Kind kind, BlockPos target, Block type, Predicate<BlockPos> workBounds) {
        this.kind = kind;
        this.target = target;
        this.type = type;
        this.workBounds = workBounds;
        treeLease = kind == Kind.TREE ? UUID.randomUUID() : null;
    }

    static BlockPos findBlock(Villager worker, ServerLevel level, Block type) {
        return findBlock(worker, level, type, pos -> true);
    }

    static BlockPos findBlock(Villager worker, ServerLevel level, Block type, Predicate<BlockPos> bounds) {
        var plots = Plots.of(level);
        var center = worker.blockPosition();
        BlockPos closest = null;
        double distance = Double.MAX_VALUE;
        for (var pos : BlockPos.betweenClosed(center.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                center.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            double candidate = pos.distToCenterSqr(worker.position());
            if (candidate >= distance || !level.isLoaded(pos)) continue;
            var state = level.getBlockState(pos);
            if (!state.is(type) || !breakable(level, pos, state) || !usable(worker, level, plots, pos) || !bounds.test(pos)) continue;
            closest = pos.immutable();
            distance = candidate;
        }
        return closest;
    }

    /// Проверяет доступность клетки для порученной работы.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param plots Реестр участков измерения.
    /// @param pos Позиция блока в мире.
    /// @return true при доступной позиции и разрешённом участке.
    public static boolean usable(Villager worker, ServerLevel level, Plots plots, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos)
            && level.isLoaded(pos) && plots.allowsHarvest(pos, worker.getUUID());
    }

    /// Проверяет допустимость снятия блока с учётом его состояния и содержимого.
    /// @param level Серверное измерение.
    /// @param pos Позиция блока в мире.
    /// @param state Состояние блока.
    /// @return true для блока, разрешённого к снятию.
    public static boolean breakable(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0;
    }

    @Override
    boolean advance(Villager worker, ServerLevel level, CompoundTag home) {
        if (kind == Kind.PICKUP) {
            boolean working = GroundItems.collectNow(worker, level, progress, Territory.around(target), SEARCH_RADIUS);
            if (working) Activity.set(home, Activity.action(progress));
            if (progress.getBooleanOr("full", false)) home.putBoolean("full", true);
            return working;
        }
        if (!usable(worker, level, Plots.of(level), target) || !workBounds.test(target)) return blocked(worker, level, "target_unavailable");
        if (kind == Kind.TREE) return fell(worker, level, home);
        if (!Territory.enter(worker, level, target) || !Access.reach(worker, progress, target, Territory.around(target), 1)) {
            Activity.set(home, "walking");
            return true;
        }
        return kind == Kind.PLACE ? placeBlock(worker, level, home) : breakBlock(worker, level, home);
    }

    private boolean breakBlock(Villager worker, ServerLevel level, CompoundTag home) {
        var state = level.getBlockState(target);
        if (expected == null) expected = state;
        if (state != expected || type != null && !state.is(type)) return blocked(worker, level, "target_block_changed");
        if (!breakable(level, target, state)) return blocked(worker, level, "target_block_unbreakable");
        if (new PersonalStorage(level, worker.getUUID()).inUse(target)) return blocked(worker, level, "storage_in_use");
        var tool = worker.getMainHandItem();
        Activity.set(home, "dismantling");
        var removal = new BlockRemoval(worker, progress, target, state);
        if (!removal.ready("breakTime", 100, removal.duration(tool))) return true;
        if (kind == Kind.CUT_SOIL) {
            removal.clearBasement(worker.getInventory(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            return false;
        }
        var entity = level.getBlockEntity(target);
        if (removal.remove(Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS)) {
            if (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state))
                Block.dropResources(state, level, target, entity, worker, tool);
            if (tool.isDamageableItem()) tool.hurtAndBreak(1, worker, EquipmentSlot.MAINHAND);
            ResidentDiagnostics.workDone(worker, level, "break_block", target);
        } else return blocked(worker, level, "block_removal_failed");
        return false;
    }

    private boolean placeBlock(Villager worker, ServerLevel level, CompoundTag home) {
        if (!TerrainSurface.replaceable(level, target)
            || !level.getEntitiesOfClass(LivingEntity.class, new AABB(target), LivingEntity::isAlive).isEmpty())
            return blocked(worker, level, "placement_cell_occupied");
        if (!placementAllowed(worker, level)) return blocked(worker, level, "placement_neighbour_protected");
        var bag = worker.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            if (!bag.getItem(i).is(type.asItem()) || !(bag.getItem(i).getItem() instanceof BlockItem)) continue;
            var stock = new Stock(bag);
            var item = stock.takeOne(i);
            Activity.set(home, "building");
            if (!stock.commit(() -> BlockPlacement.placeItem(worker, progress, target, item)))
                return blocked(worker, level, "block_placement_failed");
            ResidentDiagnostics.workDone(worker, level, "place_block", target);
            return false;
        }
        return blocked(worker, level, "block_not_available_in_inventory");
    }

    private boolean placementAllowed(Villager worker, ServerLevel level) {
        var plots = Plots.of(level);
        if (type instanceof DoorBlock || type instanceof DoublePlantBlock || type.asItem() instanceof DoubleHighBlockItem) {
            var upper = target.above();
            return usable(worker, level, plots, upper) && workBounds.test(upper);
        }
        if (type instanceof BedBlock) {
            WorkAction.look(worker, progress, target);
            var head = target.relative(Direction.fromYRot(worker.yBodyRot));
            return usable(worker, level, plots, head) && workBounds.test(head);
        }
        return true;
    }

    private boolean fell(Villager worker, ServerLevel level, CompoundTag home) {
        if (root == null) {
            root = SiteTrees.rootAt(level, target, Territory.around(target), worker.getUUID());
            if (root == null) return blocked(worker, level, "tree_root_not_found");
            survey = new TreeSurvey(level, root, Territory.around(root), false, worker.getUUID());
            if (home.contains("axe")) progress.putInt("axe", home.getIntOr("axe", -1));
        }
        if (!Territory.enter(worker, level, root)) {
            Activity.set(home, "walking");
            return true;
        }
        if (survey != null) {
            Activity.set(home, "searching_trees");
            if (!survey.step(level)) return true;
            if (!survey.includes(target) || !survey.within(workBounds)) return blocked(worker, level, "tree_outside_work_area");
            if (!survey.reserve(level, treeLease, progress)) return blocked(worker, level, "tree_reservation_failed");
            survey = null;
        }
        var forest = new Forestry(worker, level, progress, Territory.around(root), Wood.of(home),
            worker.getUUID(), worker.getInventory(), treeLease, workBounds);
        forest.harvest(100, false);
        Activity.set(home, Activity.action(progress));
        if (!progress.getBooleanOr("full", false)) {
            boolean unfinished = Forestry.unfinishedTrunk(progress);
            if (!unfinished && progress.contains("tree")) ResidentDiagnostics.workDone(worker, level, "fell_tree", root);
            return unfinished;
        }
        home.putBoolean("full", true);
        return blocked(worker, level, "inventory_full");
    }

    private boolean blocked(Villager worker, ServerLevel level, String reason) {
        ResidentDiagnostics.issue(worker, level, "explicit_work", target, reason, "kind=" + kind);
        return false;
    }

    @Override
    void finish(ServerLevel level) {
        if (treeLease != null && level != null) Plots.of(level).release(treeLease);
    }
}
