package dev.livingvillages.trade;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.BlockRemoval;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.navigation.RouteCooldown;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;

/// Углубляет открытый забой по полосам, оставляя лестничный ход к поверхности.
/// @param worker Житель, выполняющий работу.
/// @param level Серверное измерение.
/// @param data Сохраняемое состояние жителя.
/// @param corner Начало рабочей области в блоках мира.
public record Quarry(Villager worker, ServerLevel level, CompoundTag data, BlockPos corner) {
    private static final Recipe STAIRS = new Recipe(Items.COBBLESTONE_STAIRS, 4, Items.COBBLESTONE, 6, 0);
    private static final Recipe SANDSTONE_STAIRS = new Recipe(Items.SANDSTONE_STAIRS, 4, Items.SANDSTONE, 6, 0);
    private static final Recipe RED_SANDSTONE_STAIRS = new Recipe(Items.RED_SANDSTONE_STAIRS, 4, Items.RED_SANDSTONE, 6, 0);

    /// Находит уровень доступной кирки шахтёра.
    /// @param worker Житель, выполняющий действие.
    /// @return Уровень подходящей кирки.
    public static int rank(Villager worker) {
        return Equipment.HandTool.PICK.rank(worker.getInventory());
    }

    static boolean pick(ItemStack stack) { return Equipment.HandTool.PICK.accepts(stack); }
    static boolean shovel(ItemStack stack) { return Equipment.HandTool.SHOVEL.accepts(stack); }
    /// Выбирает кирку, необходимую для указанного уровня шахтёра.
    /// @param tier Уровень дома или оборудования.
    /// @return Предмет требуемой кирки.
    public static Item required(int tier) { return Equipment.HandTool.PICK.items().get(Equipment.requiredRank(tier)); }
    /// Выбирает рабочую кирку из инвентаря шахтёра.
    /// @param worker Житель, выполняющий действие.
    /// @return Подходящая стопка инструмента или пустая стопка.
    public static ItemStack tool(Villager worker) {
        return Equipment.HandTool.PICK.held(worker.getInventory());
    }

    static boolean suitable(ServerLevel level, BlockPos corner) {
        if (corner.getY() - 12 < level.getMinY() || !Access.stand(level, corner.offset(2, 0, 7))) return false;
        for (int z = 6; z < 10; z++) {
            var entry = corner.offset(3, 0, z);
            var surface = TerrainSurface.above(level, entry.getX(), entry.getZ());
            if (Math.abs(surface.getY() - entry.getY()) > 1 || !dry(level, entry) || !dry(level, entry.below())) return false;
        }
        return true;
    }

    void advance() {
        var pick = tool(worker);
        if (pick.isEmpty()) {
            ResidentDiagnostics.issue(worker, level, "quarry", corner, "missing_pickaxe", "");
            return;
        }
        ResidentDiagnostics.resolved(worker, level, "quarry", corner);
        int row = data.getIntOr("quarryRow", 0);
        int step = data.getIntOr("quarryStairRow", 0);
        if (step < row && advanceStairs(step)) return;
        if (row >= 10) return;
        int floor = corner.getY() - row - 2;
        int cursor = data.getIntOr("quarryCell", 0);
        int height = corner.getY() - floor;
        var target = target(row, cursor);
        if (cursor >= height * 4) {
            data.putInt("quarryRow", row + 1);
            data.putInt("quarryCell", 0);
            return;
        }
        if (level.isOutsideBuildHeight(target)) {
            ResidentDiagnostics.issue(worker, level, "quarry", target, "outside_build_height", "");
            return;
        }
        if (!level.isLoaded(target)) {
            ResidentDiagnostics.issue(worker, level, "quarry", target, "chunk_unloaded", "");
            return;
        }
        var state = level.getBlockState(target);
        if (state.isAir()) {
            ResidentDiagnostics.resolved(worker, level, "quarry", target);
            next(cursor);
            return;
        }
        boolean surfaceCover = target.getY() == corner.getY() && TerrainSurface.replaceable(level, target);
        if (!surfaceCover && !natural(state)) {
            logBlockedBlock(target, state, "unsupported_block", pick);
            return;
        }
        if (state.requiresCorrectToolForDrops() && !pick.isCorrectToolForDrops(state)) {
            logBlockedBlock(target, state, "wrong_pickaxe", pick);
            return;
        }
        if (!dry(level, target)) {
            logBlockedBlock(target, state, "wet_or_unloaded_neighbor", pick);
            return;
        }
        Activity.set(data, "mining");
        if (!clearWorkspace(target, new AABB(target).expandTowards(0, 1, 0))) {
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == target.asLong()) {
                ResidentDiagnostics.issue(worker, level, "quarry", target, "no_path", "");
            }
            return;
        }
        var tool = digTool(state, pick);
        WorkDisplay.show(worker, tool);
        var removal = new BlockRemoval(worker, data, target, state);
        if (!removal.ready("quarryTime", Needs.speed(data), removal.duration(tool))) return;
        var result = removal.collect(worker.getInventory(), Block.getDrops(state, level, target, null, worker, tool),
            Block.UPDATE_ALL);
        if (result == BlockRemoval.Result.REMOVED) {
            ResidentDiagnostics.resolved(worker, level, "quarry", target);
            next(cursor);
        } else if (result == BlockRemoval.Result.FULL) {
            ResidentDiagnostics.issue(worker, level, "quarry", target, "inventory_full", "");
        }
    }

    private void logBlockedBlock(BlockPos target, BlockState state, String reason, ItemStack pick) {
        if (!ResidentDiagnostics.enabled(level)) return;
        ResidentDiagnostics.issue(worker, level, "quarry", target, reason,
            "block=" + BuiltInRegistries.BLOCK.getKey(state.getBlock())
                + " | pickaxe=" + BuiltInRegistries.ITEM.getKey(pick.getItem()));
    }

    private ItemStack digTool(BlockState state, ItemStack pick) {
        return state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? Equipment.HandTool.SHOVEL.held(worker.getInventory()) : pick;
    }

    private BlockPos target(int row, int cursor) {
        return corner.offset(3 + row, -(cursor / 4), 6 + cursor % 4);
    }

    List<Item> suitablePicks() {
        int row = data.getIntOr("quarryRow", 0);
        int cell = data.getIntOr("quarryCell", 0);
        if (row >= 10 || cell >= (row + 2) * 4) return List.of();
        var pos = target(row, cell);
        if (!level.isLoaded(pos)) return List.of();
        var state = level.getBlockState(pos);
        if (!natural(state) || !dry(level, pos) || !state.requiresCorrectToolForDrops()
            || tool(worker).isCorrectToolForDrops(state)) return List.of();
        return Equipment.HandTool.PICK.items().stream().filter(item -> new ItemStack(item).isCorrectToolForDrops(state)).toList();
    }

    private Recipe stairRecipe() {
        var bag = worker.getInventory();
        var wood = Wood.of(data);
        var wooden = new Recipe(wood.block("stairs"), 4, wood.block("planks"), 6, 0);
        return List.of(STAIRS, SANDSTONE_STAIRS, RED_SANDSTONE_STAIRS, wooden).stream()
            .filter(recipe -> bag.countItem(recipe.output().asItem()) > 0 || recipe.ready(bag)).findFirst().orElse(null);
    }

    boolean needsStairSupplies() {
        int step = data.getIntOr("quarryStairRow", 0);
        var pos = stepPosition(step);
        return step < data.getIntOr("quarryRow", 0) && level.isLoaded(pos) && level.getBlockState(pos).isAir()
            && dry(level, pos) && stairRecipe() == null;
    }

    private BlockPos stepPosition(int row) {
        return corner.offset(3 + row, -row - 1, 7);
    }

    private boolean advanceStairs(int row) {
        var pos = stepPosition(row);
        var retries = new RouteCooldown(data, "quarryStairRoutes", level.getGameTime());
        if (!retries.allows(pos) || !level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        if (state.is(BlockTags.STAIRS)) {
            data.putInt("quarryStairRow", row + 1);
            return true;
        }
        if (!state.isAir() || !dry(level, pos)) {
            retries.defer(pos);
            return false;
        }
        var recipe = stairRecipe();
        if (recipe == null) return false;
        var bag = worker.getInventory();
        if (bag.countItem(recipe.output().asItem()) == 0) {
            if (Recipe.advance(data, "quarryStairs", Needs.speed(data))) recipe.craft(bag);
            return true;
        }
        if (!clearWorkspace(pos, new AABB(pos))) {
            if (data.getLongOr("unreachable", Long.MIN_VALUE) != pos.asLong()) return true;
            retries.defer(pos);
            return false;
        }
        Activity.set(data, "quarry_stairs");
        var stock = new Stock(bag);
        var stairs = (StairBlock)recipe.output();
        if (stock.take(stairs, 1) && stock.commit(() -> level.getBlockState(pos) == state
            && BlockPlacement.place(worker, data, pos, stairs.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST), Block.UPDATE_ALL, 100))) data.putInt("quarryStairRow", row + 1);
        return true;
    }

    private boolean clearWorkspace(BlockPos pos, AABB space) {
        var area = Territory.around(corner);
        if (worker.getBoundingBox().intersects(space)) {
            DryRoute.approach(worker, level, area, pos, space);
            return false;
        }
        return level.getEntitiesOfClass(LivingEntity.class, space, LivingEntity::isAlive).isEmpty()
            && Access.reach(worker, data, pos, area, 1);
    }

    private static boolean dry(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos).isEmpty()) return false;
        for (var face : Direction.values()) {
            var adjacent = pos.relative(face);
            if (!level.isLoaded(adjacent) || !level.getFluidState(adjacent).isEmpty()) return false;
        }
        return true;
    }

    private static boolean natural(BlockState state) {
        return !state.hasBlockEntity() && (Groundwork.dirtLike(state) || state.is(BlockTags.SAND)
            || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Tags.BlockItems.ORES.block())
            || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) || state.is(Blocks.GRAVEL));
    }

    private void next(int cursor) {
        data.putInt("quarryCell", cursor + 1);
        data.remove("quarryTime");
    }
}
