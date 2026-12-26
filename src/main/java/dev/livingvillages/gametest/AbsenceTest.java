package dev.livingvillages.gametest;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.forestry.Seedlings;
import dev.livingvillages.forestry.Wood;
import dev.livingvillages.resident.CatchUp;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;

/// Проверяет полный цикл выгрузки, сохранения и возвращения владельца с пропущенным временем.
final class AbsenceTest {
    private static final ChunkPos CENTER = new ChunkPos(1000, 1000);
    private static final BlockPos PLOT = new BlockPos(16002, 211, 16002);
    private final GameTestHelper helper;
    private final ServerLevel level;
    private UUID owner;
    private Villager returned;
    private final java.util.List<Villager> group = new java.util.ArrayList<>();
    private int steps;

    AbsenceTest(GameTestHelper helper) {
        this.helper = helper;
        level = helper.getLevel();
    }

    void run() {
        tickets(true);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(loaded(), "Initial load"))
            .thenExecute(this::prepare)
            .thenWaitUntil(() -> helper.assertTrue(level.getEntity(owner) == null
                && level.getChunkSource().getChunkNow(CENTER.x(), CENTER.z()) == null, "Unload"))
            .thenExecute(() -> {
                ((ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime() + 48000);
                tickets(true);
            })
            .thenWaitUntil(() -> helper.assertTrue(loaded() && level.getEntity(owner) instanceof Villager, "Reload"))
            .thenExecute(this::resume)
            .thenExecuteFor(900, this::step)
            .thenExecute(this::verify)
            .thenExecute(this::queueWorkers)
            .thenExecuteFor(6, this::drain)
            .thenExecute(() -> {
                helper.assertTrue(steps == 150, "Lost or repeated group updates " + steps);
                tickets(false);
            })
            .thenSucceed();
    }

    private boolean loaded() {
        return level.areEntitiesActuallyLoadedAndTicking(CENTER) && Territory.around(PLOT).loaded(level);
    }

    private void tickets(boolean add) {
        for (var type : java.util.List.of(TicketType.PLAYER_LOADING, TicketType.PLAYER_SIMULATION)) {
            if (add) level.getChunkSource().addTicketWithRadius(type, CENTER, 3);
            else level.getChunkSource().removeTicketWithRadius(type, CENTER, 3);
        }
    }

    private void prepare() {
        var worker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        owner = worker.getUUID();
        worker.setNoAi(true);
        worker.setPersistenceRequired();
        var job = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.VILLAGER_PROFESSION,
            net.minecraft.resources.Identifier.parse("livingvillages:lumberjack"));
        worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), job));
        worker.setHealth(12);
        var data = Worker.state(worker, level);
        data.putLong("plot", PLOT.asLong());
        data.putInt("energy", 21000);
        data.putInt("axe", 0);
        data.putInt("wake", 7);
        data.putInt("hours", 6);
        data.putInt("efficiency", 100);
        var lot = PlotLayout.of(data);
        data.putLong("bench", lot.bench().asLong());
        helper.assertTrue(Plots.of(level).reserve(owner, lot), "Plot unavailable");
        for (var pos : BlockPos.betweenClosed(PLOT.below(), PLOT.offset(8, -1, 11))) {
            level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        }
        worker.setPos(PLOT.getX() + .5, PLOT.getY(), PLOT.getZ() + 10.5);
        helper.assertTrue(level.addFreshEntity(worker), "Spawn worker");
        level.setBlockAndUpdate(lot.bench(), Blocks.CRAFTING_TABLE.defaultBlockState());
        var sites = new HouseSites(level, worker, data);
        sites.placeChest(lot.store(), null);
        var materials = new Stock(sites.inventory());
        Blueprint.get(1, new Wood("oak"), 0).bill().forEach((item, count) -> {
            for (int i = 0; i < count; i++) {
                helper.assertTrue(materials.add(java.util.List.of(new ItemStack(item))), "Stock overflow");
            }
        });
        materials.commit(() -> true);
        CatchUp.snapshot(data, level.getGameTime(), 3200, Routine.profile(worker, data), 0);
        tickets(false);
    }

    private void resume() {
        returned = (Villager)level.getEntity(owner);
        var data = Worker.state(returned, level);
        CatchUp.snapshot(data, level.getGameTime(), 3200, Routine.profile(returned, data), 0);
        long pending = data.getLongOr("pending", 0);
        helper.assertTrue(pending >= 12000 && pending < 18000, "Expected two work days, got " + pending);
    }

    private void step() {
        var data = Worker.state(returned, level);
        if (data.getLongOr("pending", 0) > 0) {
            helper.assertTrue(CatchUp.run(returned, level, data), "Replay stalled");
        }
    }

    private void verify() {
        var data = Worker.state(returned, level);
        helper.assertTrue(data.getIntOr("tier", 0) == 1 && data.getLongOr("pending", -1) == 0
            && !CatchUp.run(returned, level, data), "Incomplete or duplicate work");
        helper.assertTrue(returned.getHealth() == 12 && data.getIntOr("energy", 0) == 21000, "Offline needs");
        for (var part : Blueprint.current(data).parts()) {
            helper.assertTrue(level.getBlockState(PLOT.offset(part.offset())).is(part.state().getBlock()), "Missing part");
        }
        helper.assertTrue(new HouseSites(level, returned, data).inventory().countItem(Blocks.OAK_LOG.asItem()) == 0,
            "Unexpected logs");
    }

    private void queueWorkers() {
        for (int i = 0; i < 50; i++) {
            var worker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.LOAD);
            var data = Worker.state(worker, level);
            data.putLong("plot", PLOT.asLong());
            for (int z = 0; z < 3; z++) Seedlings.plant(data, PLOT.offset(-5, 0, z));
            Seedlings.accrue(data, 4096, 1);
            group.add(worker);
        }
    }

    private void drain() {
        int admitted = 0;
        for (var worker : group) {
            var data = Worker.state(worker, level);
            if (CatchUp.run(worker, level, data)) admitted++;
        }
        helper.assertTrue(admitted <= 32, "Replay exceeded the default tick budget");
        steps += admitted;
    }
}
