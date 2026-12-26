package dev.livingvillages.trade;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.OrderSupplies;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyVisits;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/// Готовит начальное хозяйство шахтёра, крафтит у рабочего блока и пользуется печью, если она есть.
record MinerWorkshop(Villager worker, ServerLevel level, CompoundTag data) {
    private static final Recipe FURNACE = new Recipe(Items.FURNACE, 1, Items.COBBLESTONE, 8, 0);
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
                if (SupplyVisits.request(worker, level, data, plank.asItem(), bag.countItem(Items.STICK) < 2 ? 5 : 3))
                    return true;
            } else {
                if (Access.station(worker, data, pos)) craft(recipe);
                return !data.contains("unreachable");
            }
        }
        if (Quarry.rank(worker) < 2 && bag.countItem(Items.COBBLESTONE) >= 3 && bag.countItem(Items.STICK) < 2
            && bag.countItem(plank.asItem()) < 2 && SupplyVisits.request(worker, level, data, plank.asItem(), 2))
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
            if (Access.station(worker, data, pos)) craft(recipe);
            return !data.contains("unreachable");
        }
        if (data.getBooleanOr("masonry", false) && (bag.countItem(Items.SAND) >= 4
            || bag.countItem(Items.SANDSTONE) >= 6)) {
            if (Access.station(worker, data, pos)) stonework();
            return !data.contains("unreachable");
        }
        boolean stoneAge = MinerStock.stoneAge(data);
        if (new MinerStock(worker, level, data, pos).produce(stoneAge)) return true;
        if (stoneAge && workFurnace(pos)) return true;
        var stocks = new HouseSites(level, worker, data).inventory();
        if (stocks != null && stocks.countItem(Items.TORCH) < 64 && bag.countItem(Items.STICK) == 0
            && stocks.countItem(Items.STICK) == 0 && stocks.countItem(Items.COAL) + stocks.countItem(Items.CHARCOAL) > 0)
            return SupplyVisits.request(worker, level, data, Items.STICK, 4);
        return false;
    }

    private boolean workFurnace(BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof FurnaceBlockEntity furnace) return smelt(pos, furnace);
        var plot = PlotLayout.of(data).origin();
        var cached = BlockPos.of(data.getLongOr("minerFurnace", pos.asLong()));
        if (level.isLoaded(cached) && level.getBlockEntity(cached) instanceof FurnaceBlockEntity furnace) return smelt(cached, furnace);
        var spot = furnaceSpot(pos);
        if (spot == null) return false;
        var bag = worker.getInventory();
        if (bag.countItem(Items.FURNACE) == 0) {
            if (!FURNACE.canCraft(bag)) return false;
            if (Access.station(worker, data, pos)) craft(FURNACE);
            return data.getLongOr("unreachable", Long.MIN_VALUE) != pos.asLong();
        }
        var area = Territory.around(plot);
        var space = new net.minecraft.world.phys.AABB(spot);
        if (worker.getBoundingBox().intersects(space)) {
            DryRoute.approach(worker, level, area, spot, space);
            return true;
        }
        if (!Access.reach(worker, data, spot, area, 1)) return data.getLongOr("unreachable", Long.MIN_VALUE) != spot.asLong();
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, space,
            net.minecraft.world.entity.LivingEntity::isAlive).isEmpty()) return false;
        var stock = new Stock(bag);
        if (stock.take(Items.FURNACE, 1) && stock.commit(() -> level.getBlockState(spot).isAir()
            && BlockPlacement.place(worker, data, spot, Blocks.FURNACE.defaultBlockState(), Block.UPDATE_ALL, 100)))
            data.putLong("minerFurnace", spot.asLong());
        return true;
    }

    private BlockPos furnaceSpot(BlockPos station) {
        var plan = Blueprint.current(data);
        var door = PlotLayout.of(data).origin().offset(plan.entry());
        var threshold = door.relative(plan.front().getOpposite());
        for (var pos : BlockPos.betweenClosed(station.offset(-4, 0, -4), station.offset(4, 0, 4))) {
            if (pos.equals(threshold) || !level.isLoaded(pos) || !level.getBlockState(pos).isAir()
                || !Access.supported(level, pos) || !HomeEntry.indoors(level, data, pos)) continue;
            int walls = 0;
            for (var face : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                var side = pos.relative(face);
                if (level.getBlockState(side).isFaceSturdy(level, side, face.getOpposite())) walls++;
            }
            if (walls >= 2) return pos.immutable();
        }
        return null;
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
        var house = new HouseSites(level, worker, data);
        var chest = house.busy() ? null : house.inventory();
        Container supplies = chest == null ? bag : new net.minecraft.world.CompoundContainer(chest, bag);
        var output = furnace.getItem(2);
        boolean take = !output.isEmpty() && bag.canAddItem(output);
        boolean fill = furnace.getItem(0).isEmpty() && furnace.getItem(1).isEmpty()
            && supplies.countItem(Items.COBBLESTONE) >= 16
            && (supplies.countItem(Items.COAL) > 0 || supplies.countItem(Items.CHARCOAL) > 0);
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
            var stock = new Stock(supplies);
            var fuel = supplies.countItem(Items.COAL) > 0 ? Items.COAL : Items.CHARCOAL;
            if (stock.take(Items.COBBLESTONE, 8) && stock.take(fuel, 1)) {
                stock.commit();
                furnace.setItem(0, new net.minecraft.world.item.ItemStack(Items.COBBLESTONE, 8));
                furnace.setItem(1, new net.minecraft.world.item.ItemStack(fuel));
            }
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
