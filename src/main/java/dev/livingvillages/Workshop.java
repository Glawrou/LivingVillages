package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class Workshop implements Economy {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final HouseSites sites;
    private final BlockPos bench;
    private BlockPos store;
    private final Territory area;
    private final Wood wood;

    Workshop(Villager worker, ServerLevel level, CompoundTag data) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        area = Territory.around(plot);
        sites = new HouseSites(level, worker, data);
        bench = data.contains("building") && data.contains("bench")
            ? BlockPos.of(data.getLongOr("bench", 0)) : sites.bench();
        store = sites.stores().getFirst();
        wood = new Wood(data.getStringOr("wood", "oak"));
    }

    private boolean unavailable(BlockPos pos) {
        return data.getCompoundOrEmpty("storeRetries").getLongOr(Long.toString(pos.asLong()), 0) > level.getGameTime();
    }

    private BlockPos chooseStore(boolean depositing) {
        BlockPos best = null;
        double score = Double.NEGATIVE_INFINITY;
        for (var pos : sites.stores()) {
            if (unavailable(pos) || !level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity box)
                || !worker.getStringUUID().equals(box.getPersistentData().getStringOr("livingvillages", ""))) continue;
            double rank = -pos.distToCenterSqr(worker.position());
            if (data.getLongOr("route", Long.MIN_VALUE) == pos.asLong()) rank += 100;
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == pos.asLong()) rank -= 100000;
            if (depositing) {
                for (int i = 0; i < box.getContainerSize(); i++) {
                    var stored = box.getItem(i);
                    if (stored.isEmpty() || stored.getCount() < stored.getMaxStackSize()
                        && worker.getInventory().hasAnyMatching(s -> ItemStack.isSameItemSameComponents(stored, s)
                            && worker.getInventory().countItem(s.getItem()) > keep(s))) {
                        rank += 10000;
                        break;
                    }
                }
            } else if (!box.isEmpty()) rank += 10000;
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
        if (Access.reach(worker, data, store)) return true;
        if (data.getLongOr("unreachable", Long.MIN_VALUE) == store.asLong()) {
            var retries = data.getCompoundOrEmpty("storeRetries");
            retries.putLong(Long.toString(store.asLong()), level.getGameTime() + 100);
            data.put("storeRetries", retries);
        }
        return false;
    }

    private int targetStock(net.minecraft.world.item.Item item, int boxes) {
        if (item == wood.block("planks").asItem() || item == wood.block("log").asItem()
            || item == wood.block("slab").asItem() || item == wood.block("stairs").asItem()) {
            return 64 * Math.max(1, 2 * boxes);
        }
        return Integer.getInteger("livingvillages.stock", 8);
    }

    private boolean timed(String task, long ticks) {
        if (level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)) {
            Activity.set(data, "walking");
            if (!Access.beside(worker, data, bench, area)) return false;
        }
        Activity.set(data, "crafting");
        if (!task.equals(data.getStringOr("task", ""))) data.remove("craft");
        data.putString("task", task);
        long elapsed = data.getLongOr("craft", 0) + ticks;
        data.putLong("craft", elapsed % 2000);
        return elapsed >= 2000;
    }

    private boolean restore(Container inventory, BlockPos pos, boolean table, long ticks) {
        if (!Territory.replaceable(level, pos)) return true;
        var plank = wood.block("planks");
        int cost = table ? 4 : 8;
        if (inventory.countItem(plank.asItem()) < cost) {
            var recipe = Recipe.supplies(wood).getFirst();
            if (!recipe.ready(inventory)) return false;
            if (timed("planks", ticks)) recipe.craft(inventory);
            return true;
        }
        if (table && !Access.reach(worker, data, pos)) return true;
        if (!timed(table ? "table" : "chest", ticks)) return true;
        var stock = new Stock(inventory);
        if (stock.take(plank, cost)) carryStation(stock, pos, table, ticks);
        return true;
    }

    private void carryStation(Stock stock, BlockPos pos, boolean table, long ticks) {
        if (!stock.commit(() -> true)) return;
        data.putLong("stationCargo", pos.asLong());
        data.putBoolean("cargoTable", table);
        placeCargo(ticks);
    }

    private void placeCargo(long ticks) {
        var pos = BlockPos.of(data.getLongOr("stationCargo", 0));
        var state = data.getBooleanOr("cargoTable", false) ? Blocks.CRAFTING_TABLE.defaultBlockState()
            : sites.chestState(pos);
        if (BlockPlacement.station(worker, data, pos, state, ticks)) {
            data.remove("stationCargo");
            data.remove("cargoTable");
        }
    }

    static void close(Villager worker, ServerLevel level, CompoundTag data) {
        if (!data.contains("lid") || data.getLongOr("lid", 0) > level.getGameTime()) return;
        var pos = BlockPos.of(data.getLongOr("lidAt", PlotLayout.of(data).store().asLong()));
        if (!level.isLoaded(pos)) return;
        level.blockEvent(pos, Blocks.CHEST, 1, ChestBlockEntity.getOpenCount(level, pos));
        data.remove("lid");
    }

    private int keep(ItemStack stack) {
        return stack.is(wood.seed().asItem()) ? wood.width() * wood.width() : stack.is(Items.APPLE) ? 3 : 0;
    }

    private void deposit() {
        if (!(level.getBlockEntity(store) instanceof ChestBlockEntity box)) return;
        var stock = new Stock(box);
        if (!data.getBooleanOr("replay", false)) {
            level.blockEvent(store, Blocks.CHEST, 1, 1);
            data.putLong("lid", level.getGameTime() + 12);
            data.putLong("lidAt", store.asLong());
        }
        var bag = worker.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty()) continue;
            int keep = keep(stack);
            int amount = Math.min(stack.getCount(), bag.countItem(stack.getItem()) - keep);
            if (amount <= 0) continue;
            int moved = stock.insert(stack.copyWithCount(amount));
            if (moved > 0) bag.removeItem(i, moved);
        }
        stock.commit(() -> true);
        if (bag.canAddItem(new ItemStack(wood.block("log")))) {
            data.remove("full");
            data.remove("blocked");
        } else data.putString("blocked", "stock_full");
    }

    /** Выполняет восстановление, разгрузку или доступный рецепт.
     * @param workTicks бюджет в сотых долях тика
     * @return истина, если лесоруб занят или запас достаточен
     */
    @Override
    public boolean advance(long workTicks) {
        return advance(workTicks, workTicks);
    }

    boolean advance(long workTicks, long buildingTicks) {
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
        Container all = chest == null ? bag : new CompoundContainer(chest, bag);
        if (!level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)) {
            if (chest != null && !visitStore(false)) return true;
            return restore(all, bench, true, workTicks);
        }
        if (data.contains("yardCargo")) {
            return new Construction(worker, level, data, new net.minecraft.world.SimpleContainer(27)).advance(buildingTicks);
        }
        if (chest == null) return restore(bag, store, false, workTicks);
        boolean full = data.getBooleanOr("full", false);
        var rebuild = new Rebuild(worker, level, data, chest);
        if (data.getIntOr("tier", 0) > 0 && chest.getContainerSize() < 27 * sites.stores().size()) {
            if (repairChest(chest, workTicks)) return true;
        }
        var house = new Construction(worker, level, data, chest);
        if (house.advance(buildingTicks)) return true;
        if (!full && (data.contains("tree") || data.getBooleanOr("plant", false))) return false;
        boolean carrying = bag.hasAnyMatching(stack -> !stack.isEmpty() && bag.countItem(stack.getItem()) > keep(stack));
        if (carrying || full) {
            if (full && "stock_full".equals(data.getStringOr("blocked", ""))
                && !data.contains("route") && !data.getBooleanOr("replay", false) && worker.tickCount % 20 != 0) {
                Activity.set(data, "waiting_storage");
                return true;
            }
            if (!visitStore(true)) return true;
            deposit();
            if (data.getBooleanOr("full", false)) return true;
        }
        if (!data.contains("crafting")) {
            if (!visitStore(false)) {
                if (!"waiting_storage".equals(Activity.action(data)) || data.contains("building")
                    || !bag.canAddItem(new ItemStack(wood.block("log")))) return true;
                // Нет доступа к складу. Разрешены только задачи, которым не нужны его предметы.
                data.remove("unreachable");
                return stocked(chest);
            }
            Equipment.visit(chest, data);
            if (rebuild.advance(buildingTicks)) return true;
        }
        var recipe = production(chest, house);
        if (recipe != null) {
            data.putBoolean("crafting", true);
            if (timed("craft_" + recipe.output(), workTicks)) {
                data.remove("crafting");
                if (!recipe.craft(chest)) data.putString("blocked", "stock_full");
            }
            return true;
        }
        data.remove("crafting");
        return stocked(chest);
    }

    private boolean stocked(Container chest) {
        int reserve = targetStock(wood.block("log").asItem(), chest.getContainerSize() / 27);
        int next = Equipment.nextTier(data);
        int leaves = Integer.getInteger("livingvillages.stock", 8);
        if (next > 0) {
            var bill = Upgrade.to(plan(next)).needed();
            reserve = Math.max(reserve, bill.getOrDefault(wood.block("log").asItem(), 0) + 1);
            leaves = Math.max(leaves, bill.getOrDefault(wood.block("leaves").asItem(), 0));
        }
        int missing = leaves - chest.countItem(wood.block("leaves").asItem());
        data.putInt("leafDemand", Math.clamp(missing, 0, 16));
        boolean needLeaves = missing > 0 && data.getIntOr("tier", 0) >= 3 && data.getBooleanOr("shears", false);
        Activity.set(data, "resting");
        return (!needLeaves && chest.countItem(wood.block("log").asItem()) >= reserve)
            || !new Stock(chest).add(java.util.List.of(new ItemStack(wood.block("log"))));
    }

    private boolean repairChest(Container chest, long ticks) {
        for (var part : Blueprint.current(data).chests()) {
            var pos = PlotLayout.of(data).origin().offset(part.offset());
            if (!level.isLoaded(pos) || !Territory.replaceable(level, pos)) continue;
            var stock = new Stock(chest);
            if (!stock.take(Blocks.CHEST, 1) && !stock.take(wood.block("planks"), 8)) return false;
            if (timed("chest", ticks)) carryStation(stock, pos, false, ticks);
            return true;
        }
        return false;
    }

    private Blueprint plan(int tier) {
        return Blueprint.get(tier, wood, data.getIntOr("rotation", 0));
    }

    private Recipe production(Container chest, Construction house) {
        int tier = data.getIntOr("tier", 0);
        var recipes = Recipe.supplies(wood);
        if (!data.contains("axe")) {
            var axe = Equipment.tools(wood).getFirst();
            if (axe.ready(chest)) return axe;
            if (chest.countItem(Items.STICK) < 2 && recipes.get(1).ready(chest)) return recipes.get(1);
            return recipes.getFirst().ready(chest) ? recipes.getFirst() : null;
        }
        int next = Equipment.nextTier(data);
        if (next > 0 && !externalsReady(chest, plan(next), recipes)) next = 0;
        var bill = next == 0 ? house.bill() : Upgrade.to(plan(next)).needed();
        if (tier > 0 && next == 0) {
            for (var tool : Equipment.tools(wood)) {
                if (tool.output() != Items.WOODEN_AXE && chest.countItem(tool.output().asItem()) == 0
                    && tool.ready(chest)) return tool;
            }
        }
        for (var recipe : recipes) {
            var item = recipe.output().asItem();
            int target = targetStock(item, chest.getContainerSize() / 27);
            if (next > 0) {
                target = bill.getOrDefault(item, 0);
                if (item == wood.block("planks").asItem()) {
                    if (chest.countItem(wood.block("log").asItem()) <= bill.getOrDefault(wood.block("log").asItem(), 0)) continue;
                    if (tier > 0) target += 8 * TemporaryStorage.required(chest, plan(tier));
                    target += 8;
                }
                if (item == Items.STICK) target = 8;
                if (item == Items.CHEST && tier > 0) target = plan(next).chests().size() - plan(tier).chests().size();
            } else if (item == Items.CHEST) target = 0;
            if (chest.countItem(item) < target && recipe.ready(chest)) return recipe;
        }
        return null;
    }

    private boolean externalsReady(Container chest, Blueprint target, java.util.List<Recipe> recipes) {
        for (var e : Upgrade.to(target).needed().entrySet()) {
            var item = e.getKey();
            if (item == wood.block("log").asItem() || item == wood.block("leaves").asItem()
                || recipes.stream().anyMatch(r -> r.output().asItem() == item)) continue;
            if (chest.countItem(item) < e.getValue()) return false;
        }
        return true;
    }
}
