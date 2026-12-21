package dev.livingvillages;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** Готовит начальное хозяйство шахтёра, крафтит у рабочего блока и пользуется печью, если она есть. */
record MinerWorkshop(Villager worker, ServerLevel level, CompoundTag data) {
    boolean bootstrap() {
        var wood = Wood.of(data);
        var bag = worker.getInventory();
        var planks = wood.block("planks");
        if (Quarry.rank(worker) < 0) {
            if (craft(pickPreparation(wood))) return true;
            new Forestry(worker, level, data).advance(Needs.speed(data));
            return true;
        }
        var plan = Blueprint.series(data).at(1);
        int logs = plan.bill().getOrDefault(wood.block("log").asItem(), 0);
        if (bag.countItem(Items.CHEST) < plan.chests().size()
            && bag.countItem(wood.block("log").asItem()) > logs && craft(Recipe.planks(wood))) return true;
        if (bag.countItem(Items.CHEST) < plan.chests().size() && craft(new Recipe(Items.CHEST, 1, planks, 8, 0))) return true;
        var station = plan.table().state().getBlock().asItem();
        if (bag.countItem(station) == 0) {
            var stationRecipe = Recipe.professionStations(wood).getLast();
            var next = OrderSupplies.available(bag, OrderSupplies.recipes(wood, Recipe.supplies(wood)), stationRecipe);
            if (next != null && craft(next)) return true;
        }
        if (stonework()) return true;
        if (bag.countItem(wood.block("log").asItem()) < logs + 5 || Forestry.unfinishedTrunk(data))
            return new Forestry(worker, level, data).advance(Needs.speed(data)) || Forestry.unfinishedTrunk(data);
        return false;
    }

    boolean produce() {
        var pos = BlockPos.of(data.getLongOr("bench", 0));
        if (!level.isLoaded(pos) || !Trade.MINER.matchesStation(level.getBlockState(pos))) return false;
        var bag = worker.getInventory();
        var wood = Wood.of(data);
        var plank = wood.block("planks");
        if (Quarry.rank(worker) < 0) {
            var recipe = pickPreparation(wood);
            if (!recipe.ready(bag)) {
                if (MinerRequests.boards(worker, level, data, plank.asItem(), bag.countItem(Items.STICK) < 2 ? 5 : 3))
                    return true;
            } else {
                if (Access.beside(worker, data, pos, Territory.around(pos))) craft(recipe);
                return !data.contains("unreachable");
            }
        }
        if (Quarry.rank(worker) < 2 && bag.countItem(Items.COBBLESTONE) >= 3 && bag.countItem(Items.STICK) < 2
            && bag.countItem(plank.asItem()) < 2 && MinerRequests.boards(worker, level, data, plank.asItem(), 2))
            return true;
        var recipes = List.of(
            new Recipe(Items.RED_SANDSTONE, 1, Items.RED_SAND, 4, 0),
            Recipe.sticks(wood),
            new Recipe(Items.STONE_PICKAXE, 1, Items.COBBLESTONE, 3, 2),
            new Recipe(Items.STONE_AXE, 1, Items.COBBLESTONE, 3, 2),
            new Recipe(Items.STONE_SHOVEL, 1, Items.COBBLESTONE, 1, 2),
            new Recipe(Items.STONE_HOE, 1, Items.COBBLESTONE, 2, 2),
            new Recipe(Items.STONE_SWORD, 1, Items.COBBLESTONE, 2, 1));
        for (var recipe : recipes) {
            if (recipe.output() == Items.STICK && bag.countItem(Items.STICK) >= 2
                || recipe.output() == Items.STONE_PICKAXE && Quarry.rank(worker) >= 2
                || bag.countItem(recipe.output().asItem()) >= 1 && recipe.output() != Items.SANDSTONE
                    && recipe.output() != Items.RED_SANDSTONE) continue;
            if (!recipe.ready(bag)) continue;
            if (Access.beside(worker, data, pos, Territory.around(pos))) craft(recipe);
            return !data.contains("unreachable");
        }
        if (data.getBooleanOr("masonry", false) && (bag.countItem(Items.SAND) >= 4
            || bag.countItem(Items.SANDSTONE) >= 6)) {
            if (Access.beside(worker, data, pos, Territory.around(pos))) stonework();
            return !data.contains("unreachable");
        }
        if (level.getBlockEntity(pos) instanceof FurnaceBlockEntity furnace) return smelt(pos, furnace);
        var plot = PlotLayout.of(data).origin();
        var house = new TradePlots.Home(plot, Trade.MINER.width());
        for (var neighbor : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            var beside = pos.relative(neighbor);
            if (house.overlaps(beside.getX(), beside.getZ(), beside.getX(), beside.getZ()) && level.isLoaded(beside)
                && level.getBlockEntity(beside) instanceof FurnaceBlockEntity furnace) return smelt(beside, furnace);
        }
        return false;
    }

    private Recipe pickPreparation(Wood wood) {
        var bag = worker.getInventory();
        var recipe = bag.countItem(Items.STICK) < 2 ? Recipe.sticks(wood) : Equipment.woodenPickaxe(wood);
        return recipe.ready(bag) ? recipe : Recipe.planks(wood);
    }

    private boolean stonework() {
        if (!data.getBooleanOr("masonry", false)) return false;
        var bag = worker.getInventory();
        var next = Trade.MINER.next(data.getIntOr("tier", 0));
        var desired = Blueprint.series(data).at(Math.max(1, next)).bill();
        var recipes = List.of(new Recipe(Items.CUT_SANDSTONE, 4, Items.SANDSTONE, 4, 0),
            new Recipe(Items.SANDSTONE_STAIRS, 4, Items.SANDSTONE, 6, 0),
            new Recipe(Items.SANDSTONE_SLAB, 6, Items.SANDSTONE, 3, 0),
            new Recipe(Items.SANDSTONE, 1, Items.SAND, 4, 0));
        for (var recipe : recipes) {
            int goal = Math.max(8, desired.getOrDefault(recipe.output().asItem(), 0));
            if (bag.countItem(recipe.output().asItem()) < goal && craft(recipe)) return true;
        }
        return false;
    }

    private boolean smelt(BlockPos pos, FurnaceBlockEntity furnace) {
        var bag = worker.getInventory();
        var output = furnace.getItem(2);
        boolean take = !output.isEmpty() && bag.canAddItem(output);
        boolean fill = furnace.getItem(0).isEmpty() && furnace.getItem(1).isEmpty()
            && bag.countItem(Items.COBBLESTONE) >= 16
            && (bag.countItem(Items.COAL) > 0 || bag.countItem(Items.CHARCOAL) > 0);
        if (!take && !fill) return false;
        if (!Access.beside(worker, data, pos, Territory.around(pos))) return !data.contains("unreachable");
        Activity.set(data, "smelting");
        if (take) {
            var stock = new Stock(bag);
            int amount = stock.insert(output);
            if (amount > 0) {
                furnace.removeItem(2, amount);
                stock.commit();
            }
        } else {
            furnace.setItem(0, bag.removeItemType(Items.COBBLESTONE, 8));
            var fuel = bag.countItem(Items.COAL) > 0 ? Items.COAL : Items.CHARCOAL;
            furnace.setItem(1, bag.removeItemType(fuel, 1));
        }
        return true;
    }

    private boolean craft(Recipe recipe) {
        var bag = worker.getInventory();
        if (!recipe.ready(bag)) return false;
        if (Recipe.advance(data, "miner_" + recipe.output(), Needs.speed(data))) recipe.craft(bag);
        return true;
    }
}
