package dev.livingvillages.gametest;

import dev.livingvillages.resident.CatchUp;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.village.Plots;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class RestartTest {
    private static final UUID OWNER = UUID.fromString("0a7b743a-cf0e-412d-ad8b-948e77e60632");
    private static final BlockPos PLOT = new BlockPos(2, 20, 2);
    private static final BlockPos STORE = PLOT.offset(3, 0, 10);
    private static final BlockPos BENCH = PLOT.offset(1, 0, 10);
    private static final ChunkPos CENTER = ChunkPos.containing(PLOT);

    // GameTest очищает каталог запуска до регистрации тестов. Переносим данные
    // измерения до открытия региона, не копируя блокировку первого процесса.
    static void restore() {
        String dimension = "gametestworld/dimensions/minecraft/overworld";
        Path source = Path.of("lv-test-checkpoint", dimension);
        Path target = Path.of("lv-test-resume", dimension);
        try (var paths = Files.walk(source)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                Path dest = target.resolve(source.relativize(file));
                Files.createDirectories(dest.getParent());
                Files.copy(file, dest);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    static void run(GameTestHelper helper, boolean resume) {
        var level = helper.getLevel();
        var chunks = level.getChunkSource();
        chunks.addTicketWithRadius(TicketType.PLAYER_LOADING, CENTER, 3);
        chunks.addTicketWithRadius(TicketType.PLAYER_SIMULATION, CENTER, 3);
        helper.startSequence().thenWaitUntil(() ->
            helper.assertTrue(level.areEntitiesActuallyLoadedAndTicking(CENTER)
                && (!resume || level.getEntity(OWNER) != null), "Waiting for test region")
        ).thenExecute(() -> {
            if (resume) verify(helper, level);
            else prepare(helper, level);
            chunks.removeTicketWithRadius(TicketType.PLAYER_SIMULATION, CENTER, 3);
            chunks.removeTicketWithRadius(TicketType.PLAYER_LOADING, CENTER, 3);
        }).thenSucceed();
    }

    private static void prepare(GameTestHelper helper, ServerLevel level) {
        var worker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        worker.setUUID(OWNER);
        worker.setNoAi(true);
        worker.setPersistenceRequired();
        level.setBlockAndUpdate(PLOT.below(), Blocks.STONE.defaultBlockState());
        worker.setPos(PLOT.getX() + .5, PLOT.getY(), PLOT.getZ() + .5);
        var key = ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse("livingvillages:lumberjack"));
        worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), key));
        helper.assertTrue(level.addFreshEntity(worker), "Cannot spawn owner");
        var data = Worker.state(worker, level);
        data.putLong("plot", PLOT.asLong());
        data.putLong("bench", BENCH.asLong());
        data.putInt("efficiency", 100);
        data.putInt("axe", 0);
        data.putInt("energy", 22000);
        data.putLong("pending", 60);
        worker.setHealth(13);
        helper.assertTrue(Plots.of(level).reserve(OWNER, PLOT), "Cannot register plot");
        level.setBlockAndUpdate(BENCH, Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(STORE, Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity)level.getBlockEntity(STORE);
        chest.getPersistentData().putString("livingvillages", OWNER.toString());
        chest.setItem(0, new ItemStack(Blocks.OAK_LOG, 35));
        chest.setChanged();
        helper.assertTrue(CatchUp.run(worker, level, data), "Cannot start replay");
        check(helper, chest, 2);
        helper.assertTrue(data.getLongOr("pending", 0) == 40, "Cursor before shutdown");
    }

    private static void verify(GameTestHelper helper, ServerLevel level) {
        helper.assertTrue(level.getEntity(OWNER) instanceof Villager, "Missing saved worker");
        var worker = (Villager)level.getEntity(OWNER);
        helper.assertTrue(Worker.matches(worker) && Plots.of(level).protectedAt(PLOT), "Lost job or plot");
        var chest = (ChestBlockEntity)level.getBlockEntity(STORE);
        check(helper, chest, 2);
        var data = Worker.state(worker, level);
        helper.assertTrue(data.getLongOr("pending", 0) == 40, "Duplicate budget");
        var partial = data.copy();
        int edge = 0;
        while (edge < 32 && level.getChunkSource().getChunkNow(edge + 1, 0) != null) edge++;
        helper.assertTrue(edge < 32, "No unloaded boundary");
        partial.putLong("plot", PLOT.offset(16 * edge, 0, 0).asLong());
        helper.assertTrue(!CatchUp.run(worker, level, partial) && partial.getLongOr("pending", 0) == 40
            && level.getChunkSource().getChunkNow(edge + 1, 0) == null, "Partial load consumed work or loaded a chunk");
        for (int i = 0; i < 2; i++) helper.assertTrue(CatchUp.run(worker, level, data), "Lost pending work");
        helper.assertTrue(!CatchUp.run(worker, level, data), "Duplicate operation");
        check(helper, chest, 0);
        helper.assertTrue(worker.getHealth() == 13 && data.getIntOr("energy", 0) == 22000, "Changed needs");
    }

    private static void check(GameTestHelper helper, ChestBlockEntity chest, int logs) {
        helper.assertTrue(chest != null && chest.countItem(Blocks.OAK_LOG.asItem()) == 32 + logs
            && chest.countItem(Blocks.OAK_PLANKS.asItem()) == 4 * (3 - logs), "Inventory mismatch");
    }
}
