package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class Workshop implements Economy {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos bench;
    private final BlockPos store;
    private final Territory area;
    private final Wood wood;

    Workshop(Villager worker, ServerLevel level, CompoundTag data) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        area = Territory.around(plot);
        bench = plot.offset(1, 0, 10);
        store = plot.offset(3, 0, 10);
        wood = new Wood(data.getStringOr("wood", "oak"));
    }

    private ChestBlockEntity chest() {
        if (level.getBlockEntity(store) instanceof ChestBlockEntity chest
            && chest.getPersistentData().getStringOr("livingvillages", "").equals(worker.getStringUUID())) return chest;
        return null;
    }

    private boolean timed(String task, long ticks) {
        if (!task.equals(data.getStringOr("task", ""))) data.remove("craft");
        data.putString("task", task);
        long elapsed = data.getLongOr("craft", 0) + ticks;
        if (!data.getBooleanOr("replay", false) && worker.tickCount % 8 == 0) worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        data.putLong("craft", elapsed % 2000);
        return elapsed >= 2000;
    }

    private boolean restore(Container inventory, BlockPos pos, boolean table, long ticks) {
        if (!level.getBlockState(pos).isAir()) return true;
        var plank = wood.block("planks");
        int cost = table ? 4 : 8;
        if (inventory.countItem(plank.asItem()) < cost) {
            var recipe = Recipe.supplies(wood).getFirst();
            if (!recipe.ready(inventory)) return false;
            if (timed("planks", ticks)) recipe.craft(inventory);
            return true;
        }
        if (!area.approach(worker, table ? pos : bench, 1) || !timed(table ? "table" : "chest", ticks)) return true;
        Stock stock = new Stock(inventory);
        var block = table ? Blocks.CRAFTING_TABLE : Blocks.CHEST;
        if (!stock.take(plank, cost) || !stock.commit(() -> level.setBlockAndUpdate(pos, block.defaultBlockState()))) return true;
        if (table) {
            data.putLong("bench", pos.asLong());
            worker.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), pos));
            level.getPoiManager().take(worker.getVillagerData().profession().value().heldJobSite(),
                (type, p) -> p.equals(pos), pos, 1);
        } else if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.getPersistentData().putString("livingvillages", worker.getStringUUID());
            chest.setChanged();
        }
        return true;
    }

    static void close(Villager worker, ServerLevel level, CompoundTag data) {
        if (!data.contains("lid") || data.getLongOr("lid", 0) > level.getGameTime()) return;
        var pos = BlockPos.of(data.getLongOr("plot", 0)).offset(3, 0, 10);
        if (!level.isLoaded(pos)) return;
        level.blockEvent(pos, Blocks.CHEST, 1, ChestBlockEntity.getOpenCount(level, pos));
        data.remove("lid");
    }

    private void deposit(ChestBlockEntity chest) {
        if (!data.getBooleanOr("replay", false)) {
            level.blockEvent(store, Blocks.CHEST, 1, 1);
            data.putLong("lid", level.getGameTime() + 12);
        }
        var bag = worker.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty() || stack.is(wood.seed().asItem()) || stack.is(Items.APPLE)) continue;
            Stock stock = new Stock(chest);
            if (stock.add(java.util.List.of(stack))) {
                if (stock.commit(() -> true)) bag.setItem(i, ItemStack.EMPTY);
            }
        }
        if (bag.canAddItem(new ItemStack(wood.block("log")))) data.remove("full");
    }

    /** Выполняет восстановление, разгрузку или доступный рецепт.
     * @param workTicks бюджет в сотых долях тика
     * @return истина, если лесоруб занят или запас достаточен
     */
    @Override
    public boolean advance(long workTicks) {
        if (!level.isLoaded(bench) || !level.isLoaded(store)) return true;
        var chest = chest();
        var bag = worker.getInventory();
        Container all = chest == null ? bag : new CompoundContainer(chest, bag);
        if (!level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)) {
            if (chest != null && !area.approach(worker, store, 1)) return true;
            return restore(all, bench, true, workTicks);
        }
        if (chest == null) return restore(bag, store, false, workTicks);
        boolean full = data.getBooleanOr("full", false);
        var rebuild = new Rebuild(worker, level, data, chest);
        if (data.contains("moving")) return rebuild.advance(workTicks);
        var house = new Construction(worker, level, data, chest);
        if (house.advance(workTicks)) return true;
        if (!full && (data.contains("tree") || data.getBooleanOr("plant", false))) return false;
        boolean carrying = bag.hasAnyMatching(stack -> !stack.is(wood.seed().asItem()) && !stack.is(Items.APPLE));
        if (carrying || full) {
            if (!area.approach(worker, store, 1)) return true;
            deposit(chest);
            if (data.getBooleanOr("full", false)) return true;
        }
        if (!area.approach(worker, store, 1)) return true;
        Equipment.visit(chest, data);
        if (rebuild.advance(workTicks)) return true;
        int upgrade = Equipment.nextTier(data);
        if (data.getIntOr("tier", 0) > 0) {
            for (var tool : Equipment.tools(wood)) {
                if (tool.output() == Items.WOODEN_AXE && data.contains("axe")) continue;
                if (chest.countItem(tool.output().asItem()) == 0 && tool.ready(chest)) {
                    if (timed("tool_" + tool.output(), workTicks)) tool.craft(chest);
                    return true;
                }
            }
        }
        for (var recipe : Recipe.supplies(wood)) {
            int target = recipe.output() == wood.block("planks") ? 64 : Integer.getInteger("livingvillages.stock", 8);
            if (data.getIntOr("tier", 0) == 0) {
                target = house.bill().getOrDefault(recipe.output().asItem(), 0);
                if (recipe.output() == wood.block("planks")) target += 24;
            }
            if (upgrade > 0) {
                var bill = Blueprint.get(upgrade, wood, data.getIntOr("rotation", 0)).bill();
                target = bill.getOrDefault(recipe.output().asItem(), 0);
                if (recipe.output() == wood.block("planks")) target += 32;
            }
            if (chest.countItem(recipe.output().asItem()) >= target || !recipe.ready(chest)) continue;
            if (!area.approach(worker, bench, 1)) return true;
            if (timed("craft_" + recipe.output(), workTicks)) recipe.craft(chest);
            return true;
        }
        return chest.countItem(wood.block("log").asItem()) >= 64 || !new Stock(chest).add(java.util.List.of(new ItemStack(wood.block("log"))));
    }
}
