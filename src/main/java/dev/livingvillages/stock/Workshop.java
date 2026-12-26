package dev.livingvillages.stock;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.Construction;
import dev.livingvillages.construction.HouseBooks;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.construction.Rebuild;
import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Economy;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.workstation.Workstations;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/// Управляет изготовлением и заменой рабочих блоков и производством у верстака.
public final class Workshop implements Economy {
    private final PersonalStorage storage;
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final HouseSites sites;
    private final BlockPos bench;
    private BlockPos store;
    private final Territory area;
    private final Production production;
    private final Wood wood;

    /// Связывает мастерскую с работником и порядком выбора рецептов.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param wood Семейство древесины.
    /// @param production Стратегия выбора рецептов хозяйства.
    public Workshop(Villager worker, ServerLevel level, CompoundTag data, Wood wood, Production production) {
        this.worker = worker;
        storage = new PersonalStorage(level, worker);
        this.level = level;
        this.data = data;
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        area = Territory.around(plot);
        sites = new HouseSites(level, worker, data);
        bench = data.contains("building") && data.contains("bench")
            ? BlockPos.of(data.getLongOr("bench", 0)) : sites.bench();
        store = sites.stores().getFirst();
        this.wood = wood;
        this.production = production;
    }

    private boolean unavailable(BlockPos pos) {
        return data.getCompoundOrEmpty("storeRetries").getLongOr(Long.toString(pos.asLong()), 0) > level.getGameTime();
    }

    private BlockPos chooseStore(boolean depositing) {
        BlockPos best = null;
        double score = Double.NEGATIVE_INFINITY;
        for (var pos : sites.stores()) {
            if (unavailable(pos)) continue;
            var box = storage.at(pos);
            if (box == null) continue;
            double rank = -pos.distToCenterSqr(worker.position());
            if (data.getLongOr("route", Long.MIN_VALUE) == pos.asLong()) rank += 100;
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == pos.asLong()) rank -= 100000;
            if (depositing) {
                if (Stock.canDeposit(box, worker.getInventory(), production::keep)) rank += 10000;
            } else if (!box.isEmpty()) rank += 10000 + Equipment.upgrade(box, data) * 10000;
            if (best == null || rank > score) {
                best = pos;
                score = rank;
            }
        }
        return best;
    }

    private boolean visitStore(boolean depositing) {
        Activity.set(data, depositing ? "depositing" : "collecting");
        var selected = chooseStore(depositing);
        if (selected == null) {
            Activity.set(data, "waiting_storage");
            return false;
        }
        store = selected;
        if (Access.chest(worker, data, store, 1)) return true;
        if (data.getLongOr("unreachable", Long.MIN_VALUE) == store.asLong()) {
            var retries = data.getCompoundOrEmpty("storeRetries");
            retries.putLong(Long.toString(store.asLong()), level.getGameTime() + 100);
            data.put("storeRetries", retries);
        }
        return false;
    }

    private boolean timed(String task, long ticks) {
        if (Workstations.lumberjack(level.getBlockState(bench))) {
            if (!Access.station(worker, data, bench)) return false;
        }
        return Recipe.advance(data, task, ticks);
    }

    private boolean restore(Container inventory, BlockPos pos, boolean table, long ticks) {
        if (!TerrainSurface.replaceable(level, pos)) return true;
        if (table) return restoreChoppingBlock(inventory, pos, ticks);
        int cost = 8;
        var recipe = Recipe.stationPlanks(wood, inventory, cost, data.getIntOr("tier", 0) == 0);
        var plank = recipe.output();
        if (inventory.countItem(plank.asItem()) < cost) {
            if (!recipe.ready(inventory)) return false;
            if (timed("planks", ticks)) recipe.craft(inventory);
            return true;
        }
        if (!timed("chest", ticks)) return true;
        var stock = new Stock(inventory);
        if (stock.take(plank, cost)) carryStation(stock, pos, false, ticks);
        return true;
    }

    private boolean restoreChoppingBlock(Container inventory, BlockPos pos, long ticks) {
        var output = LivingVillages.workstations().chopping();
        var stock = new Stock(inventory);
        if (stock.take(output, 1)) {
            if (Access.reach(worker, data, pos) && timed("table", ticks)) {
                Workstations.remember(data, output.defaultBlockState());
                carryStation(stock, pos, true, ticks);
            }
            return true;
        }
        return craftChoppingBlock(inventory, ticks);
    }

    private boolean craftChoppingBlock(Container inventory, long ticks) {
        var required = Recipe.professionStations(wood).getFirst();
        var recipe = OrderSupplies.available(inventory, OrderSupplies.recipes(wood, Recipe.supplies(wood)), required);
        if (recipe == null) return false;
        if (timed("craft_" + recipe.output(), ticks)) recipe.craft(inventory);
        return true;
    }

    private boolean replaceOldBench(Container stockroom, long ticks) {
        var replacement = LivingVillages.workstations().chopping();
        var stock = new Stock(stockroom);
        if (!stock.take(replacement, 1)) return craftChoppingBlock(stockroom, ticks);
        if (!Access.beside(worker, data, bench, area)) return true;
        Activity.set(data, "placing_bench");
        var recovered = new ItemStack(Blocks.CRAFTING_TABLE);
        boolean stored = stock.add(java.util.List.of(recovered));
        if (stock.commit(() -> level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)
            && BlockPlacement.place(worker, data, bench, replacement.defaultBlockState(),
                Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS, ticks))) {
            if (!stored) Block.popResource(level, worker.blockPosition(), recovered);
            sites.bind(bench);
        }
        return true;
    }

    private void carryStation(Stock stock, BlockPos pos, boolean table, long ticks) {
        stock.commit();
        data.putLong("stationCargo", pos.asLong());
        data.putBoolean("cargoTable", table);
        placeCargo(ticks);
    }

    private void placeCargo(long ticks) {
        var pos = BlockPos.of(data.getLongOr("stationCargo", 0));
        var state = data.getBooleanOr("cargoTable", false) ? Workstations.lumberjack(data).defaultBlockState()
            : sites.chestState(pos);
        if (BlockPlacement.station(worker, data, pos, state, ticks)) {
            if (state.is(Blocks.CHEST)) sites.restoreChestPair(pos);
            data.remove("stationCargo");
            data.remove("cargoTable");
        }
    }

    private void deposit() {
        var box = storage.at(store);
        if (box == null) return;
        var stock = new Stock(box);
        var bag = worker.getInventory();
        stock.deposit(bag, production::keep);
        if (bag.canAddItem(production.product())) {
            data.remove("full");
            data.remove("blocked");
        } else data.putString("blocked", "stock_full");
    }

    /// Выполняет восстановление, разгрузку или доступный рецепт.
    /// @param workTicks бюджет в сотых долях тика
    /// @return истина, если лесоруб занят или запас достаточен
    @Override
    public boolean advance(long workTicks) {
        return advance(workTicks, workTicks);
    }

    /// Продолжает изготовление припасов и установку рабочих станций.
    /// @param workTicks Прогресс изготовления в сотых долях игрового такта.
    /// @param buildingTicks Прогресс установки станции в сотых долях игрового такта.
    /// @return true, если работа мастерской заняла текущий такт.
    public boolean advance(long workTicks, long buildingTicks) {
        if (data.contains("stationCargo")) {
            placeCargo(buildingTicks);
            return true;
        }
        if (data.contains("moving") || data.contains("building")) {
            if (sites.busy()) {
                Activity.set(data, "waiting_storage");
                return true;
            }
        }
        if (!level.isLoaded(bench) || !level.isLoaded(store)) return true;
        Container chest = sites.inventory();
        if (data.contains("moving")) return new Rebuild(worker, level, data, chest).advance(buildingTicks);
        var bag = worker.getInventory();
        // Не прерываем рубку ради первого же бревна для верстака или сундука.
        if ((chest == null || !Workstations.lumberjack(level.getBlockState(bench)))
            && Forestry.unfinishedTrunk(data) && !data.getBooleanOr("full", false)) return false;
        Container all = chest == null ? bag : new CompoundContainer(chest, bag);
        if (!Workstations.lumberjack(level.getBlockState(bench))) {
            if (chest != null && !visitStore(false)) return true;
            return restore(all, bench, true, workTicks);
        }
        if (data.contains("yardCargo")) {
            return new Construction(worker, level, data, new net.minecraft.world.SimpleContainer(27)).advance(buildingTicks);
        }
        if (chest == null) return restore(bag, store, false, workTicks);
        boolean full = data.getBooleanOr("full", false);
        var rebuild = new Rebuild(worker, level, data, chest);
        if (data.getIntOr("tier", 0) > 0 && (chest.getContainerSize() < 27 * sites.stores().size()
            || data.getBooleanOr("splitStores", false) && worker.tickCount % 20 == 0)) {
            if (repairChest(all, workTicks)) return true;
        }
        if (level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)) return replaceOldBench(all, workTicks);
        var house = new Construction(worker, level, data, chest);
        if (house.advance(buildingTicks)) return true;
        if (!full && (data.contains("tree") || data.getBooleanOr("plant", false))) return false;
        boolean carrying = bag.hasAnyMatching(stack -> !stack.isEmpty() && bag.countItem(stack.getItem()) > production.keep(stack));
        if (carrying || full) {
            if (HouseBooks.store(worker, level, data)) return true;
            if (full && "stock_full".equals(data.getStringOr("blocked", ""))
                && !data.contains("route") && !data.getBooleanOr("replay", false) && worker.tickCount % 20 != 0) {
                Activity.set(data, "waiting_storage");
                return true;
            }
            if (!visitStore(true)) return true;
            deposit();
            if (data.getBooleanOr("full", false)) return true;
        }
        if (Equipment.upgrade(chest, data) > 0) {
            var selected = chooseStore(false);
            if (selected != null && Equipment.upgrade(storage.at(selected), data) > 0) {
                if (!visitStore(false)) return true;
                Equipment.visit(storage.at(store), data);
            }
        }
        if (rebuild.advance(buildingTicks)) return true;
        var recipe = production.choose(chest, house.bill());
        if (recipe != null) {
            data.putBoolean("crafting", true);
            if (timed("craft_" + recipe.output(), workTicks)) {
                if (recipe.craft(chest)) OrderSupplies.produced(data, recipe);
                else {
                    data.remove("crafting");
                    data.putString("blocked", "stock_full");
                }
            }
            return true;
        }
        data.remove("crafting");
        return stocked(chest);
    }

    private boolean stocked(Container chest) {
        Activity.set(data, "resting");
        return production.stocked(chest);
    }

    private boolean repairChest(Container materials, long ticks) {
        for (var part : Blueprint.current(data).chests()) {
            var pos = PlotLayout.of(data).origin().offset(part.offset());
            if (!level.isLoaded(pos) || !TerrainSurface.replaceable(level, pos)) continue;
            var stock = new Stock(materials);
            if (!stock.take(Blocks.CHEST, 1) && !stock.take(wood.block("planks"), 8)
                && !stock.takeMatching(stack -> stack.is(net.minecraft.tags.ItemTags.LOGS), 2)) return false;
            if (timed("chest", ticks)) carryStation(stock, pos, false, ticks);
            return true;
        }
        return false;
    }
}
