package dev.livingvillages;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Собирает материалы и выполняет сохранённый заказ на стройку дома новой профессии. */
final class TradeHouseWork {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private final ServerLevel level;
    private final Villager owner;
    private final Villager builder;
    private final CompoundTag resident;
    private final CompoundTag action;
    private final CompoundTag project;
    private final BlockPos origin;
    private final Blueprint plan;
    private final TradeCargo cargo;

    TradeHouseWork(ServerLevel level, Villager owner, Villager builder, CompoundTag project) {
        this.level = level;
        this.owner = owner;
        this.builder = builder;
        this.project = project;
        resident = Worker.state(owner, level);
        action = Worker.state(builder, level);
        origin = BlockPos.of(resident.getLongOr("plot", 0));
        plan = Blueprint.series(resident).at(project.getIntOr("target", 1));
        cargo = new TradeCargo(level, project);
    }

    private record Changes(List<Blueprint.Part> remove, List<Blueprint.Part> place, Map<Item, Integer> cost) {}
    private static final Map<Blueprint, Map<Blueprint, Changes>> CHANGES = new java.util.IdentityHashMap<>();

    static Map<Item, Integer> materialCost(Blueprint before, Blueprint after) {
        return planChanges(before, after).cost();
    }

    private static Changes planChanges(Blueprint before, Blueprint after) {
        return CHANGES.computeIfAbsent(after, ignored -> new java.util.IdentityHashMap<>())
            .computeIfAbsent(before, old -> changes(old, after));
    }

    private static Changes changes(Blueprint before, Blueprint after) {
        var old = new HashMap<BlockPos, Blueprint.Part>();
        if (before != null) for (var part : before.footprint()) old.put(part.offset(), part);
        var place = new ArrayList<Blueprint.Part>();
        for (var part : after.footprint()) {
            if (part.equals(old.get(part.offset()))) old.remove(part.offset());
            else place.add(part);
        }
        var remove = new ArrayList<Blueprint.Part>();
        if (before != null) {
            for (var part : before.footprint().reversed()) {
                if (!part.state().isAir() && !part.state().is(Blocks.DIRT_PATH) && old.containsKey(part.offset()))
                    remove.add(part);
            }
        }
        var cost = new HashMap<Item, Integer>();
        for (var part : place) for (var stack : part.materials()) cost.merge(stack.getItem(), stack.getCount(), Integer::sum);
        for (var part : remove) for (var stack : part.materials()) cost.merge(stack.getItem(), -stack.getCount(), Integer::sum);
        cost.values().removeIf(count -> count <= 0);
        return new Changes(List.copyOf(remove), List.copyOf(place), Map.copyOf(cost));
    }

    private Changes changes() {
        int tier = project.getIntOr("from", 0);
        return planChanges(tier == 0 ? null : Blueprint.series(resident).at(tier), plan);
    }

    private Map<Item, Integer> missing(Changes changes) {
        var missing = new HashMap<Item, Integer>();
        for (var entry : changes.cost().entrySet()) {
            int remaining = entry.getValue() - Furnishings.count(cargo, entry.getKey());
            if (remaining > 0) missing.put(entry.getKey(), remaining);
        }
        return missing;
    }

    boolean canFund() {
        if (project.contains("phase")) return true;
        var changes = changes();
        if (!canStart(changes)) return false;
        var needed = missing(changes);
        var bag = builder.getInventory();
        needed.replaceAll((item, count) -> count - Furnishings.count(bag, item));
        needed.values().removeIf(count -> count <= 0);
        if (needed.isEmpty()) return true;
        for (var source : sources(needed)) {
            var stack = new ItemStack(source.item());
            needed.replaceAll((item, count) -> Furnishings.accepts(item, stack) ? count - source.count() : count);
        }
        return needed.values().stream().allMatch(count -> count <= 0);
    }

    private List<VillageStock.Source> sources(Map<Item, Integer> needed) {
        var stock = Plots.of(level).villages().stock();
        var origin = builder.blockPosition();
        return stock.findMaterials(level, resident.getStringOr("village", ""), needed,
            pos -> pos.distSqr(origin) <= 64 * 64);
    }

    private boolean gather(Changes changes) {
        var needed = missing(changes);
        if (needed.isEmpty()) return true;
        var bag = builder.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            var stack = bag.getItem(i);
            for (var entry : needed.entrySet()) {
                if (!Furnishings.accepts(entry.getKey(), stack)) continue;
                var stock = new Stock(cargo);
                int moved = stock.insert(stack.copyWithCount(Math.min(stack.getCount(), entry.getValue())));
                if (moved == 0) return false;
                bag.removeItem(i, moved);
                stock.commit();
                cargo.save();
                return false;
            }
        }
        var sources = sources(needed);
        if (sources.isEmpty()) {
            Activity.set(action, "waiting_storage");
            defer();
            return false;
        }
        var skip = new RouteCooldown(action, "tradeStoreRetry", level.getGameTime());
        for (var source : sources) {
            if (!skip.allows(source.pos())) continue;
            Activity.set(action, "collecting");
            if (!Territory.enter(builder, level, source.pos())) return false;
            if (!Access.chest(builder, action, source.pos(), Territory.around(source.pos()), 1)) {
                if (action.getLongOr("unreachable", Long.MIN_VALUE) == source.pos().asLong()) skip.defer(source.pos());
                return false;
            }
            if (!Plots.of(level).villages().stock().transfer(level, resident.getStringOr("village", ""), source, cargo)
                    .isEmpty()) cargo.save();
            return false;
        }
        defer();
        return false;
    }

    boolean advance() {
        var changes = changes();
        String phase = project.getStringOr("phase", "");
        if (phase.isEmpty()) {
            if (!gather(changes)) return false;
            if (!canStart(changes)) {
                defer();
                return false;
            }
            project.putString("phase", "remove");
            phase = "remove";
        }
        int cursor = project.getIntOr("cursor", 0);
        if (phase.equals("remove")) {
            if (cursor < changes.remove().size()) {
                if (remove(changes.remove().get(cursor))) project.putInt("cursor", cursor + 1);
                return false;
            }
            project.putString("phase", "place");
            project.putInt("cursor", 0);
            cursor = 0;
        }
        if (cursor < changes.place().size()) {
            if (place(changes.place().get(cursor))) project.putInt("cursor", cursor + 1);
            return false;
        }
        return finish();
    }

    private void defer() { project.putLong("retry", level.getGameTime() + 80); }

    private boolean canStart(Changes changes) {
        var replacements = new java.util.HashSet<BlockPos>();
        for (var part : changes.remove()) {
            var pos = origin.offset(part.offset());
            if (!level.isLoaded(pos) || !part.matches(level.getBlockState(pos))) return false;
            replacements.add(pos);
        }
        for (var part : changes.place()) {
            var pos = origin.offset(part.offset());
            if (!level.isLoaded(pos)) return false;
            if (replacements.contains(pos)) continue;
            var state = level.getBlockState(pos);
            if (!part.matches(state) && !canClear(part, state) && !Territory.replaceable(level, pos)) return false;
        }
        return true;
    }

    private boolean canClear(Blueprint.Part part, BlockState state) {
        return part.offset().getY() < 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty()
            && (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.DIRT_PATH)
                || part.state().isAir() && state.is(BlockTags.BASE_STONE_OVERWORLD));
    }

    private boolean workAt(BlockPos pos) {
        return Territory.enter(builder, level, pos) && Territory.around(pos).approachBlock(builder, origin, pos);
    }

    private boolean remove(Blueprint.Part part) {
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        if (state.isAir()) return true;
        if (!part.matches(state)) {
            defer();
            return false;
        }
        if (!workAt(pos)) return false;
        if (new PersonalStorage(level, owner).inUse(pos)) return false;
        Activity.set(action, "dismantling");
        var removal = new BlockRemoval(builder, action, pos, state);
        if (!removal.ready("tradeBreak", 100, 2000)) return false;
        var material = new ArrayList<>(part.materials());
        if (level.getBlockEntity(pos) instanceof Container storage) {
            for (int i = 0; i < storage.getContainerSize(); i++) material.add(storage.getItem(i).copy());
        }
        if (removal.collect(cargo, material, FLAGS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS)
                != BlockRemoval.Result.REMOVED) return false;
        action.remove("tradeBreak");
        cargo.save();
        return true;
    }

    private boolean place(Blueprint.Part part) {
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        if (part.matches(state)) return true;
        if (!workAt(pos)) return false;
        Activity.set(action, "building");
        if (part.state().is(Blocks.DIRT_PATH) && (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK))) {
            return level.getBlockState(pos.above()).isAir()
                && BlockPlacement.place(builder, action, pos, part.state(), FLAGS, 100);
        }
        if (canClear(part, state)) {
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.above()), LivingEntity::isAlive).isEmpty()) return false;
            var removal = new BlockRemoval(builder, action, pos, state);
            if (removal.ready("tradeBreak", 100, removal.duration(ItemStack.EMPTY))
                && removal.excavate(cargo, FLAGS) == BlockRemoval.Result.REMOVED) {
                action.remove("tradeBreak");
                cargo.save();
            }
            return false;
        }
        if (part.state().isAir() || !Territory.replaceable(level, pos)) {
            defer();
            return false;
        }
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty()) return false;
        var stock = new Stock(cargo);
        for (var stack : part.materials()) {
            if (!stock.take(stack.getItem(), stack.getCount())) {
                var more = new Changes(List.of(), List.of(), Map.of(stack.getItem(), stack.getCount()));
                gather(more);
                return false;
            }
        }
        var desired = Furnishings.colored(part.state(), resident.getStringOr("villageColor", ""));
        if (!stock.commit(() -> level.getBlockState(pos) == state
            && BlockPlacement.place(builder, action, pos, desired, FLAGS, 100))) return false;
        if (desired.is(Blocks.CHEST)) new PersonalStorage(level, owner).mark(pos);
        if (part.equals(plan.table())) Workplace.bind(owner, level, resident, pos);
        if (desired.getBlock() instanceof SignBlock) HouseSign.write(level, pos, plan.tier(), plan.trade());
        Furnishings.applyBanner(level, pos, resident.getStringOr("village", ""));
        cargo.save();
        return true;
    }

    private boolean finish() {
        var storage = new PersonalStorage(level, owner);
        for (var part : plan.chests()) {
            var box = storage.at(origin.offset(part.offset()));
            if (box == null) return false;
            Stock.transfer(cargo, box);
            if (cargo.isEmpty()) break;
        }
        cargo.save();
        if (!cargo.isEmpty()) return false;
        for (var part : plan.parts()) {
            if (part.state().getBlock() instanceof SignBlock)
                HouseSign.write(level, origin.offset(part.offset()), plan.tier(), plan.trade());
        }
        resident.putInt("tier", plan.tier());
        Workplace.bind(owner, level, resident, origin.offset(plan.table().offset()));
        if (!plan.beds().isEmpty()) resident.putLong("assignedBed", origin.offset(plan.beds().getFirst()).asLong());
        Plots.of(level).villages().registerTradeHouse(origin, resident, owner.getUUID());
        return true;
    }
}
