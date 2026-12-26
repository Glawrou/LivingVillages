package dev.livingvillages.construction;

import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.Workplace;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.site.DirtGathering;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.PlotClearing;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.site.SiteTrees;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyVisits;
import dev.livingvillages.stock.TradeCargo;
import dev.livingvillages.stock.VillageStock;
import dev.livingvillages.trade.TradeHousing;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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

/// Собирает материалы и выполняет сохранённый заказ на стройку дома новой профессии.
public final class TradeHouseWork {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private final ServerLevel level;
    private final Villager owner;
    private final UUID plotId;
    private final PersonalStorage storage;
    private final Villager builder;
    private final CompoundTag resident;
    private final CompoundTag action;
    private final CompoundTag project;
    private final BlockPos origin;
    private final Blueprint plan;
    private final TradeCargo cargo;

    /// Подготавливает работы по проекту ремесленного дома для выбранного строителя.
    /// @param level Серверное измерение.
    /// @param owner Хозяин дома.
    /// @param builder Житель, выполняющий строительство.
    /// @param project Изменяемое состояние проекта.
    public TradeHouseWork(ServerLevel level, Villager owner, Villager builder, CompoundTag project) {
        this(level, owner, owner.getUUID(), Worker.state(owner, level), builder, project);
    }

    /// Подготавливает работы по проекту ремесленного дома для выбранного строителя.
    /// @param level Серверное измерение.
    /// @param order Зарегистрированный проект ремесленника.
    /// @param builder Житель, выполняющий строительство.
    public TradeHouseWork(ServerLevel level, TradePlots.Project order, Villager builder) {
        this(level, null, order.id(), order.data(), builder, order.work());
    }

    private TradeHouseWork(ServerLevel level, Villager owner, UUID plotId, CompoundTag data,
            Villager builder, CompoundTag project) {
        this.level = level;
        this.owner = owner;
        this.plotId = plotId;
        storage = new PersonalStorage(level, plotId);
        this.builder = builder;
        this.project = project;
        resident = data;
        action = Worker.state(builder, level);
        origin = BlockPos.of(resident.getLongOr("plot", 0));
        plan = Blueprint.series(resident).tradeTarget(project.getIntOr("target", 1));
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
        cost.remove(Blocks.DIRT.asItem());
        cost.values().removeIf(count -> count <= 0);
        return new Changes(List.copyOf(remove), List.copyOf(place), Map.copyOf(cost));
    }

    private Changes changes() {
        int tier = project.getIntOr("from", 0);
        return planChanges(tier == 0 ? null : Blueprint.series(resident).at(tier), plan);
    }

    private Map<Item, Integer> missing(Map<Item, Integer> cost) {
        var missing = new HashMap<Item, Integer>();
        for (var entry : cost.entrySet()) {
            int remaining = entry.getValue() - Furnishings.count(cargo, entry.getKey());
            if (remaining > 0) missing.put(entry.getKey(), remaining);
        }
        return missing;
    }

    /// Проверяет готовность проекта и доступность расходных материалов.
    /// @param demand Необходимые материалы и их количество.
    /// @return true, если проект можно запустить или продолжить с доступными запасами.
    public boolean canFund(Map<Item, Integer> demand) {
        var changes = changes();
        var phase = project.getStringOr("phase", "");
        if (phase.isEmpty() && !canStart(changes, project.getIntOr("from", 0) == 0)) {
            resident.putString("blocked", "site not ready");
            ResidentDiagnostics.issue(builder, level, "construction", origin, "site_not_ready", "");
            return false;
        }
        if (phase.isEmpty() && project.getIntOr("from", 0) == 0) {
            var plots = Plots.of(level);
            var house = new TradePlots.Home(origin, plan.trade().width());
            var village = resident.getStringOr("village", "");
            plots.villages().planNetwork(level, plots, village);
            if (!plots.villages().connectFront(level, plots, village, house, TradeHousing.frontExit(house, plan))) {
                resident.putString("blocked", "road access");
                ResidentDiagnostics.issue(builder, level, "construction", origin, "road_access", "");
                return false;
            }
        }
        var needed = missing(phase.isEmpty() ? changes.cost() : currentPlacementCost(changes, phase));
        var bag = builder.getInventory();
        needed.replaceAll((item, count) -> count - Furnishings.count(bag, item));
        needed.values().removeIf(count -> count <= 0);
        for (var source : sources(needed, false)) {
            var stack = new ItemStack(source.item());
            needed.replaceAll((item, count) -> Furnishings.accepts(item, stack) ? count - source.count() : count);
        }
        needed.values().removeIf(count -> count <= 0);
        if (!needed.isEmpty()) {
            needed.forEach((item, count) -> demand.merge(item, count, Math::max));
            resident.putString("blocked", "missing " + needed.keySet().iterator().next());
            if (ResidentDiagnostics.enabled(level)) {
                String items = needed.entrySet().stream()
                    .map(entry -> BuiltInRegistries.ITEM.getKey(entry.getKey()) + " x" + entry.getValue())
                    .sorted().collect(java.util.stream.Collectors.joining(", "));
                ResidentDiagnostics.issue(builder, level, "construction", origin, "missing_materials", "missing=" + items);
            }
        } else {
            resident.remove("blocked");
            ResidentDiagnostics.resolved(builder, level, "construction", origin);
        }
        return needed.isEmpty();
    }

    private Map<Item, Integer> currentPlacementCost(Changes changes, String phase) {
        int cursor = project.getIntOr("cursor", 0);
        if (!phase.equals("place") || cursor >= changes.place().size()) return Map.of();
        var part = changes.place().get(cursor);
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos) || Groundwork.soil(part.state()) || part.matches(level.getBlockState(pos)))
            return Map.of();
        var cost = new HashMap<Item, Integer>();
        for (var stack : part.materials()) cost.merge(stack.getItem(), stack.getCount(), Integer::sum);
        return cost;
    }

    /// Проверяет готовность площадки к началу строительства.
    /// @return true, если работы можно начинать.
    public boolean siteReady() {
        return canStart(changes(), true);
    }

    private List<VillageStock.Source> sources(Map<Item, Integer> needed, boolean reachableOwner) {
        var stock = Plots.of(level).villages().stock();
        return stock.findMaterials(level, resident.getStringOr("village", ""), needed,
            pos -> reachableOwner ? SupplyVisits.available(builder, level, action, pos) : PersonalStorage.owner(level, pos) != null);
    }

    private boolean gather(Map<Item, Integer> cost) {
        var needed = missing(cost);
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
        var sources = sources(needed, true);
        if (sources.isEmpty()) {
            Activity.set(action, "waiting_storage");
            defer();
            return false;
        }
        for (var source : sources) {
            if (SupplyVisits.collect(builder, level, action, source, bag, 1)) return false;
        }
        defer();
        return false;
    }

    /// Выполняет следующий этап проекта ремесленного дома.
    /// @return true, когда строительство завершено.
    public boolean advance() {
        if (builder.getPose() == net.minecraft.world.entity.Pose.SLEEPING || builder.isSleeping() || action.contains("floorSleep"))
            Resting.wake(builder, action);
        var changes = changes();
        String phase = project.getStringOr("phase", "");
        Activity.set(action, switch (phase) {
            case "trees" -> "searching_trees";
            case "remove" -> "dismantling";
            case "soil" -> "grading";
            default -> "building";
        });
        boolean newHouse = project.getIntOr("from", 0) == 0;
        if (!project.getBooleanOr("professionStation", false)) {
            if (phase.equals("remove") || phase.equals("place")) project.putInt("cursor", 0);
            project.putBoolean("professionStation", true);
        }
        if (!project.getBooleanOr("surfaceSoil", false)) {
            if (phase.equals("remove") || phase.equals("place")) project.putInt("cursor", 0);
            project.putBoolean("surfaceSoil", true);
        }
        if (phase.isEmpty()) {
            if (!gather(changes.cost())) return false;
            if (!canStart(changes, newHouse)) {
                defer();
                return false;
            }
            phase = newHouse ? "trees" : "remove";
            project.putString("phase", phase);
        }
        boolean needsClearing = newHouse && !project.getBooleanOr("clearedFiveBlockMargin", false);
        if (needsClearing && !clearSite()) return false;
        if (phase.equals("trees")) {
            if (!canStart(changes, false)) {
                defer();
                return false;
            }
            project.putString("phase", "remove");
            phase = "remove";
        }
        if (needsClearing) project.putBoolean("clearedFiveBlockMargin", true);
        int cursor = project.getIntOr("cursor", 0);
        if (phase.equals("remove")) {
            if (cursor < changes.remove().size()) {
                if (remove(changes.remove().get(cursor))) project.putInt("cursor", cursor + 1);
                return false;
            }
            project.putString("phase", "soil");
            project.putInt("cursor", 0);
            cursor = 0;
            phase = "soil";
        }
        if (phase.equals("soil")) {
            if (!gatherDirt(changes.place())) return false;
            DirtGathering.finish(action);
            project.putString("phase", "place");
        }
        if (cursor < changes.place().size()) {
            if (place(changes.place().get(cursor))) project.putInt("cursor", cursor + 1);
            return false;
        }
        return finish();
    }

    private boolean gatherDirt(List<Blueprint.Part> parts) {
        int needed = 0;
        for (var part : parts) {
            if (!Groundwork.soil(part.state())) continue;
            var pos = origin.offset(part.offset());
            if (!level.isLoaded(pos)) return false;
            if (!part.matches(level.getBlockState(pos))) needed++;
        }
        if (cargo.countItem(Blocks.DIRT.asItem()) >= needed) return true;
        var center = center();
        if (DirtGathering.advance(builder, level, action, Territory.around(center), center, cargo, 100)) cargo.save();
        return false;
    }

    private void defer() { project.putLong("retry", level.getGameTime() + 80); }

    private BlockPos center() {
        int half = plan.trade().width() / 2;
        return origin.offset(half, 0, half);
    }

    private boolean clearSite() {
        var center = center();
        var area = Territory.around(center);
        var plots = Plots.of(level);
        var ownerId = plotId;
        if (plots.tradePlots().home(ownerId) == null) return false;
        if (!project.contains("clearing")) {
            var roots = SiteTrees.roots(level, PlotLayout.squareFootprint(origin, plan.trade().width()), center, ownerId);
            if (roots.isEmpty()) return true;
            var clearing = new CompoundTag();
            clearing.putLongArray("roots", roots.stream().mapToLong(BlockPos::asLong).toArray());
            clearing.put("work", new CompoundTag());
            project.put("clearing", clearing);
            plots.finishSurvey(builder.getUUID());
        }
        if (!Territory.enter(builder, level, center)) return false;
        var clearing = project.getCompoundOrEmpty("clearing");
        var work = clearing.getCompoundOrEmpty("work");
        if (action.contains("axe")) work.putInt("axe", action.getIntOr("axe", -1));
        else work.remove("axe");
        Activity.set(work, "searching_trees");
        var forest = new Forestry(builder, level, work, area, plan.wood(), ownerId, cargo);
        var result = PlotClearing.advanceRoots(builder, level, work, clearing, area, forest, ownerId);
        Activity.set(action, Activity.action(work));
        if (result == PlotClearing.Step.HARVESTED) {
            cargo.save();
            return false;
        }
        if (result == PlotClearing.Step.WORKING) return false;
        project.remove("clearing");
        if (result == PlotClearing.Step.DONE) return false;
        forest.clearTree(false);
        defer();
        return false;
    }

    private boolean canStart(Changes changes, boolean allowTrees) {
        var replacements = new java.util.HashSet<BlockPos>();
        for (var part : changes.remove()) {
            var pos = origin.offset(part.offset());
            if (!level.isLoaded(pos)) return false;
            var state = level.getBlockState(pos);
            if (!part.matchesExisting(state) && !alreadyUpdated(part, state)) return false;
            replacements.add(pos);
        }
        for (var part : changes.place()) {
            var pos = origin.offset(part.offset());
            if (!level.isLoaded(pos)) return false;
            if (replacements.contains(pos) || part.state().is(Blocks.DIRT_PATH)) continue;
            var state = level.getBlockState(pos);
            if (part.matches(state) || needsStationReplacement(part, state)
                || canClear(part, state) || TerrainSurface.replaceable(level, pos)) continue;
            if (!allowTrees || !SiteTrees.clearableLog(level, pos, Territory.around(center()),
                PlotLayout.squareFootprint(origin, plan.trade().width()), plotId)) return false;
        }
        return true;
    }

    private boolean canClear(Blueprint.Part part, BlockState state) {
        return part.offset().getY() <= 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty()
            && (Groundwork.dirtLike(state) || state.is(BlockTags.SAND) || state.is(Blocks.DIRT_PATH)
                || part.offset().getY() < 0 && part.state().isAir() && state.is(BlockTags.BASE_STONE_OVERWORLD));
    }

    private boolean needsStationReplacement(Blueprint.Part part, BlockState state) {
        return part.equals(plan.table()) && state.is(plan.trade().legacyStation());
    }

    private boolean alreadyUpdated(Blueprint.Part part, BlockState state) {
        return part.offset().equals(plan.table().offset()) && part.state().is(plan.trade().legacyStation())
            && plan.table().matches(state);
    }

    private boolean workAt(BlockPos pos) {
        return workAt(pos, null);
    }

    private boolean workAt(BlockPos pos, AABB clearance) {
        boolean ready = Territory.enter(builder, level, pos) && Territory.around(pos).approachBlock(builder, origin, pos, clearance);
        if (!ready) {
            boolean unreachable = action.getLongOr("unreachable", Long.MIN_VALUE) == pos.asLong();
            Activity.set(action, unreachable ? "waiting_path" : "going_to_site");
            if (unreachable) ResidentDiagnostics.issue(builder, level, "construction", pos, "no_path", "");
        } else ResidentDiagnostics.resolved(builder, level, "construction", pos);
        return ready;
    }

    private boolean remove(Blueprint.Part part) {
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        if (state.isAir() || alreadyUpdated(part, state)) return true;
        if (!part.matchesExisting(state)) {
            defer();
            return false;
        }
        if (!workAt(pos)) return false;
        if (storage.inUse(pos)) return false;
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
        if (needsStationReplacement(part, state)) {
            remove(new Blueprint.Part(part.offset(), state));
            return false;
        }
        if (part.state().is(Blocks.DIRT_PATH)) return Roadwork.shape(builder, level, action, origin, pos, 100);
        if (Groundwork.soil(part.state()) && cargo.countItem(Blocks.DIRT.asItem()) == 0) {
            gatherDirt(List.of(part));
            return false;
        }
        var clearance = canClear(part, state) ? new AABB(pos.above()) : null;
        if (!workAt(pos, clearance)) return false;
        Activity.set(action, "building");
        if (clearance != null) {
            if (!level.getEntitiesOfClass(LivingEntity.class, clearance, LivingEntity::isAlive).isEmpty()) return false;
            var removal = new BlockRemoval(builder, action, pos, state);
            if (removal.ready("tradeBreak", 100, removal.duration(ItemStack.EMPTY))
                && removal.excavate(cargo, FLAGS) == BlockRemoval.Result.REMOVED) {
                action.remove("tradeBreak");
                cargo.save();
            }
            return false;
        }
        if (TerrainSurface.replaceable(level, pos) && !state.isAir()) {
            SiteClearance.removeVegetation(builder, action, pos, state);
            return false;
        }
        if (part.state().isAir() || !TerrainSurface.replaceable(level, pos)) {
            defer();
            return false;
        }
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty()) return false;
        var stock = new Stock(cargo);
        for (var stack : part.materials()) {
            if (!stock.take(stack.getItem(), stack.getCount())) {
                gather(Map.of(stack.getItem(), stack.getCount()));
                return false;
            }
        }
        var desired = Furnishings.colored(part.state(), resident.getStringOr("villageColor", ""));
        if (!stock.commit(() -> level.getBlockState(pos) == state
            && BlockPlacement.place(builder, action, pos, desired, FLAGS, 100))) return false;
        if (desired.is(Blocks.CHEST)) storage.mark(pos);
        if (part.equals(plan.table()) && owner != null) Workplace.bind(owner, level, resident, pos);
        if (desired.getBlock() instanceof SignBlock) HouseSign.write(level, pos, plan.tier(), plan.trade());
        Furnishings.applyBanner(level, pos, resident.getStringOr("village", ""));
        cargo.save();
        return true;
    }

    private boolean finish() {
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
        resident.putBoolean("woodenTradeStation", true);
        plan.rememberCatalog(resident);
        var station = origin.offset(plan.table().offset());
        resident.putLong("bench", station.asLong());
        if (!plan.beds().isEmpty()) resident.putLong("assignedBed", origin.offset(plan.beds().getFirst()).asLong());
        Plots.of(level).villages().registerTradeHouse(level, origin, resident, owner == null ? null : plotId);
        if (owner != null) Workplace.bind(owner, level, resident, station);
        return true;
    }
}
