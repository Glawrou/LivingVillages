package dev.livingvillages.resident.guard;

import dev.livingvillages.construction.HouseBooks;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyRun;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/// Собирает материалы и проводит обмен ингредиентов на результат только у своего стола.
record ArcherSupplies(Villager archer, ServerLevel level, CompoundTag data) {
    private static final int QUIVER = 16;
    private static final Map<Item, Integer> BOW = Map.of(Items.STICK, 3, Items.STRING, 3);
    private static final Map<Item, Integer> ARROWS = Map.of(Items.STICK, 1, Items.FLINT, 1, Items.FEATHER, 1);

    boolean prepare() {
        var bag = archer.getInventory();
        if (level.getGameTime() < data.getLongOr("nextSupplies", 0)) return false;
        if (unload()) return true;
        boolean bow = bag.countItem(Items.BOW) == 0;
        boolean arrows = bag.countItem(Items.ARROW) < QUIVER;
        if (bow && craft(BOW, new ItemStack(Items.BOW))) return true;
        if (arrows && craft(ARROWS, new ItemStack(Items.ARROW, 4))) return true;
        var request = new LinkedHashMap<Item, Integer>();
        request.put(Items.WOODEN_SWORD, 1);
        if (bow) request.putAll(BOW);
        if (arrows) ARROWS.forEach((item, count) -> request.merge(item, count, Integer::sum));
        request.put(Items.APPLE, 1);
        var run = new SupplyRun(archer, level, data);
        if (run.collect(request)) {
            Activity.set(data, "collecting");
            return true;
        }
        if (bag.countItem(Items.APPLE) == 0 && bag.canAddItem(new ItemStack(Items.APPLE))) {
            var apple = run.askForApple();
            if (!apple.isEmpty()) bag.addItem(apple);
        }
        data.putLong("nextSupplies", level.getGameTime() + 200 - Math.floorMod(archer.tickCount, 20));
        return false;
    }

    private boolean craft(Map<Item, Integer> recipe, ItemStack result) {
        var bag = archer.getInventory();
        var stock = new Stock(bag);
        var box = new HouseSites(level, archer, data).inventory();
        var reserve = box == null ? null : new Stock(box);
        for (var entry : recipe.entrySet()) {
            int carried = Math.min(entry.getValue(), bag.countItem(entry.getKey()));
            int needed = entry.getValue() - carried;
            if (carried > 0 && !stock.take(entry.getKey(), carried)) return false;
            if (needed > 0 && (reserve == null || !reserve.take(entry.getKey(), needed))) return false;
        }
        if (!stock.add(List.of(result))) return false;
        var table = BlockPos.of(data.getLongOr("bench", 0));
        if (!level.isLoaded(table) || !level.getBlockState(table).is(Blocks.FLETCHING_TABLE)) return false;
        Activity.set(data, "walking");
        if (!Access.beside(archer, data, table, Territory.around(PlotLayout.of(data).origin()))) return !data.contains("unreachable");
        if (!Recipe.advance(data, "craft_" + result.getItem(), Needs.speed(data))) return true;
        if (reserve != null) reserve.commit();
        stock.commit();
        WorkDisplay.show(archer, result);
        return true;
    }

    private int keep(ItemStack stack) {
        if (stack.is(Items.BOW) || stack.is(Items.WOODEN_SWORD)) return 1;
        if (stack.is(Items.APPLE)) return 3;
        if (stack.is(Items.ARROW)) return QUIVER + 3;
        return BOW.getOrDefault(stack.getItem(), 0) + ARROWS.getOrDefault(stack.getItem(), 0);
    }

    boolean unload() {
        if (HouseBooks.store(archer, level, data)) return true;
        var bag = archer.getInventory();
        if (!bag.hasAnyMatching(s -> !s.isEmpty() && bag.countItem(s.getItem()) > keep(s))) return false;
        var storage = new PersonalStorage(level, archer);
        for (var store : HouseSites.stores(data)) {
            var box = storage.at(store);
            if (box == null || !Stock.canDeposit(box, bag, this::keep)) continue;
            Activity.set(data, "depositing");
            if (!Access.chest(archer, data, store, 1)) return !data.contains("unreachable");
            new Stock(box).deposit(bag, this::keep);
            return bag.hasAnyMatching(s -> !s.isEmpty() && bag.countItem(s.getItem()) > keep(s));
        }
        return false;
    }
}
