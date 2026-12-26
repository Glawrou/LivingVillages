package dev.livingvillages.gametest;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.Construction;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.construction.Rebuild;
import dev.livingvillages.construction.TemporaryStorage;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.stock.Recipe;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

final class CatalogTest {
    private final GameTestHelper helper;
    private final ServerLevel level;
    private final Villager worker;
    private final CompoundTag data;
    private final BlockPos origin;

    CatalogTest(GameTestHelper helper) {
        this.helper = helper;
        level = helper.getLevel();
        worker = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, 15, 6, 16);
        origin = helper.absolutePos(new BlockPos(16, 6, 16));
        data = Worker.state(worker, level);
        data.putLong("plot", origin.asLong());
        data.putInt("axe", 5);
        data.putBoolean("replay", true);
    }

    void run(boolean rawMaterials) {
        helper.assertTrue(Plots.of(level).reserve(worker.getUUID(), origin), "Plot");
        for (int y = 1; y <= 19; y++) {
            for (int x = 16; x <= 24; x++) {
                for (int z = 16; z <= 27; z++) helper.setBlock(x, y, z, y > 5 ? Blocks.AIR : y == 5 ? Blocks.GRASS_BLOCK : Blocks.STONE);
            }
        }
        var untouched = origin.offset(0, -4, 0);
        level.setBlockAndUpdate(untouched, Blocks.DIAMOND_ORE.defaultBlockState());
        var yard = PlotLayout.of(data);
        level.setBlockAndUpdate(yard.bench(), Blocks.CRAFTING_TABLE.defaultBlockState());
        new HouseSites(level, worker, data).placeChest(yard.store(), null);
        data.putLong("bench", yard.bench().asLong());
        for (int tier = 1; tier <= Blueprint.LAST; tier++) {
            var plan = Blueprint.get(tier, new Wood("oak"), 0);
            var stock = new HouseSites(level, worker, data).inventory();
            if (rawMaterials) {
                produce(stock, plan);
            } else {
                furnish(stock, plan);
                if (tier == 5) checkObstruction(stock, plan);
                build(stock, plan);
            }
            verify(plan);
            helper.assertTrue(level.getBlockState(untouched).is(Blocks.DIAMOND_ORE), "Changed natural ore");
        }
        helper.succeed();
    }

    // Подменяем только добычу брёвен и поставки извне. Мастерская сама готовит весь деревянный комплект.
    private void produce(Container stock, Blueprint plan) {
        var recipes = Recipe.supplies(new Wood("oak"));
        var supplies = new Stock(stock);
        for (var e : plan.bill().entrySet()) {
            if (e.getKey() == Blocks.OAK_LOG.asItem()
                || recipes.stream().anyMatch(recipe -> recipe.output().asItem() == e.getKey())) continue;
            for (int i = stock.countItem(e.getKey()); i < e.getValue(); i++) {
                helper.assertTrue(supplies.add(java.util.List.of(new ItemStack(e.getKey()))), "External supplies");
            }
        }
        supplies.commit(() -> true);
        for (int i = 0; i < 5000; i++) {
            if (!Worker.workshop(worker, level, data).advance(50000)) {
                var logs = new Stock(stock);
                helper.assertTrue(logs.add(java.util.List.of(new ItemStack(Blocks.OAK_LOG, 6)))
                    && logs.commit(() -> true), "No room for logs");
            }
            if (data.getIntOr("tier", 0) == plan.tier() && !data.contains("moving")) return;
        }
        helper.fail("Production stalled at " + plan.tier() + " " + data);
    }

    private void furnish(Container stock, Blueprint plan) {
        stock.clearContent();
        var input = new SimpleContainer(stock.getContainerSize());
        for (var e : plan.bill().entrySet()) {
            for (int i = 0; i < e.getValue(); i++) {
                helper.assertTrue(input.addItem(new ItemStack(e.getKey())).isEmpty(), "Supply overflow");
            }
        }
        if (plan.tier() > 1) {
            var prev = Blueprint.current(data);
            for (int i = 0; i < TemporaryStorage.required(stock, prev); i++) {
                input.addItem(new ItemStack(Blocks.OAK_PLANKS, 8));
            }
            int extra = plan.chests().size() - prev.chests().size();
            if (extra > 0) input.addItem(new ItemStack(Blocks.CHEST, extra));
        }
        helper.assertTrue(Stock.transfer(input, stock), "Failed to stage supplies");
    }

    private void checkObstruction(Container stock, Blueprint plan) {
        var pos = origin.offset(plan.table().offset());
        var natural = level.getBlockState(pos);
        var planks = stock.countItem(Blocks.OAK_PLANKS.asItem());
        level.setBlockAndUpdate(pos, Blocks.DIAMOND_ORE.defaultBlockState());
        helper.assertTrue(!new Rebuild(worker, level, data, stock).advance(50000)
            && !data.contains("moving") && !data.contains("boxes")
            && stock.countItem(Blocks.OAK_PLANKS.asItem()) == planks
            && level.getBlockState(pos).is(Blocks.DIAMOND_ORE), "Obstructed basement");
        verify(Blueprint.current(data));
        level.setBlockAndUpdate(pos, natural);
    }

    private void build(Container source, Blueprint plan) {
        if (plan.tier() == 1) {
            var construction = new Construction(worker, level, data, source);
            for (int i = 0; i < 500 && !data.contains("tier"); i++) construction.advance(50000);
        } else {
            var rebuild = new Rebuild(worker, level, data, source);
            helper.assertTrue(rebuild.advance(50000), "Upgrade refused at " + plan.tier());
            for (int i = 0; i < 3000 && data.contains("moving"); i++) {
                var sites = new HouseSites(level, worker, data);
                new Rebuild(worker, level, data, sites.inventory()).advance(50000);
            }
        }
        helper.assertTrue(!data.contains("moving") && data.getIntOr("tier", 0) == plan.tier(),
            "Tier " + plan.tier() + " incomplete: " + data);
    }

    private void verify(Blueprint plan) {
        var sites = new HouseSites(level, worker, data);
        helper.assertTrue(level.getBlockState(sites.bench()).is(Blocks.CRAFTING_TABLE)
            && sites.inventory().getContainerSize() == 27 * plan.chests().size(), "Workstations " + plan.tier());
        for (var part : plan.parts()) {
            var p = origin.offset(part.offset());
            if (part.state().isAir() && (sites.stores().contains(p) || sites.bench().equals(p))) continue;
            helper.assertTrue(level.getBlockState(p).is(part.state().getBlock()),
                "Mismatch at tier " + plan.tier() + " " + part.offset() + " expected " + part.state());
            if (part.state().getBlock() instanceof SignBlock) {
                var sign = (SignBlockEntity)level.getBlockEntity(p);
                var lines = sign.getText(SignTextSlot.FRONT).getMessages(false);
                helper.assertTrue((sign instanceof HangingSignBlockEntity) == (plan.tier() >= 8)
                    && lines.get(2).getContents() instanceof TranslatableContents text
                    && text.getKey().equals("livingvillages.house.level")
                    && text.getArgs().length == 1 && text.getArgs()[0].equals(plan.tier()), "Sign " + plan.tier());
            }
        }
    }
}
