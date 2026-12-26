package dev.livingvillages;

import dev.livingvillages.client.render.ArmPose;
import dev.livingvillages.construction.HouseSign;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.routine.Routine;
import java.net.InetAddress;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class PairCheck {
    private static final String LANGUAGE = System.getProperty("livingvillages.pair");
    private static final boolean HOST = "en_us".equals(LANGUAGE);
    private static final int PORT = 25763;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static boolean started, clicked, passed;
    private static long deadline;
    private static Villager subject;
    private static boolean arrived;
    private static volatile boolean left;

    @SubscribeEvent
    static void client(ClientTickEvent.Post event) {
        if (LANGUAGE == null) return;
        var mc = Minecraft.getInstance();
        if (deadline == 0) deadline = System.nanoTime() + 180_000_000_000L;
        if (System.nanoTime() > deadline) throw new AssertionError("Pair timeout " + mc.gui.screen());
        if (!started) {
            if (mc.gui.overlay() != null) return;
            if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen setup) {
                setup.onClose();
                return;
            }
            if (!(mc.gui.screen() instanceof TitleScreen title)) return;
            started = true;
            mc.options.pauseOnLostFocus = false;
            mc.getLanguageManager().setSelected(LANGUAGE);
            mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
            if (HOST) {
                var settings = new LevelSettings("LV test", GameType.CREATIVE,
                    LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("LV-" + UUID.randomUUID(), settings,
                    new WorldOptions(42, false, false), WorldPresets::createNormalWorldDimensions, title);
            } else {
                String address = "127.0.0.1:" + PORT;
                ConnectScreen.startConnecting(title, mc, ServerAddress.parseString(address),
                    new ServerData("LV test", address, ServerData.Type.OTHER), true, null);
            }
            return;
        }
        if (passed) {
            if (!HOST || left) mc.stop();
            return;
        }
        if (mc.level == null || mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Villager worker) || !Worker.matches(worker) || !worker.hasCustomName()) continue;
            var pos = worker.blockPosition();
            if (!(mc.level.getBlockEntity(pos.west()) instanceof SignBlockEntity wall)
                || !(mc.level.getBlockEntity(pos.east()) instanceof SignBlockEntity hanging)) continue;
            if (!worker.isCustomNameVisible() || worker.distanceTo(mc.player) > 3) continue;
            String name = worker.getName().getString();
            if (!name.equals(HOST ? "Ivan Oakwood" : "Иван Дубов")) throw new AssertionError(name);
            if (!translated(wall, 1) || !translated(hanging, 11)) continue;
            if (!clicked && WorkDisplay.visible(worker).is(Items.WOODEN_AXE)) {
                clicked = true;
                if (!HOST) mc.gameMode.interact(mc.player, worker, new EntityHitResult(worker), InteractionHand.MAIN_HAND);
            }
            if (clicked && WorkDisplay.visible(worker).is(Items.DIAMOND_AXE)) {
                if (mc.player.containerMenu != mc.player.inventoryMenu) throw new AssertionError("Trading menu");
                var rendered = mc.getEntityRenderDispatcher().getRenderer(worker).createRenderState(worker, 0);
                if (!(rendered instanceof net.minecraft.client.renderer.entity.state.VillagerRenderState pose)
                    || pose.getRenderData(ArmPose.KEY) == null || pose.heldItem.isEmpty()) throw new AssertionError("Missing arm pose or axe");
                LOG.info("LV_PAIR_PASS {} {} {}", LANGUAGE, worker.getUUID(), name);
                passed = true;
            }
        }
    }

    private static boolean translated(SignBlockEntity sign, int tier) {
        var lines = sign.getText(SignTextSlot.FRONT).getMessages(false);
        String title = (lines.get(0).getString() + " " + lines.get(1).getString()).trim();
        return title.equals(HOST ? "Lumberjack Home" : "Дом лесоруба")
            && lines.get(2).getString().equals((HOST ? "Lv. " : "ур. ") + tier);
    }

    @SubscribeEvent
    static void server(ServerTickEvent.Post event) throws java.io.IOException {
        if (!HOST) return;
        var server = event.getServer();
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        if (subject == null) start(server, players.getFirst().blockPosition().above(15));
        if (players.size() > 1) {
            var guest = players.get(1);
            if (!arrived) {
                arrived = true;
                guest.teleportTo(subject.getX(), subject.getY(), subject.getZ() + 2);
            }
            if (Worker.state(subject, server.overworld()).getIntOr("visitor", -1) == guest.getId()) {
                WorkDisplay.show(subject, new ItemStack(Items.DIAMOND_AXE));
            }
        } else if (arrived) left = true;
    }

    private static void start(MinecraftServer server, BlockPos pos) throws java.io.IOException {
        var level = server.overworld();
        for (var floor : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, -1, 3))) {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            for (int i = 1; i <= 3; i++) level.setBlockAndUpdate(floor.above(i), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(pos.west().south(), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(pos.west(), Blocks.OAK_WALL_SIGN.defaultBlockState());
        level.setBlockAndUpdate(pos.east().above(), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.OAK_HANGING_SIGN.defaultBlockState());
        HouseSign.write(level, pos.west(), 1);
        HouseSign.write(level, pos.east(), 11);
        subject = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        subject.setNoAi(true);
        subject.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        var key = ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse("livingvillages:lumberjack"));
        subject.setVillagerData(subject.getVillagerData().withProfession(level.registryAccess(), key));
        subject.setCustomName(Routine.name(0, 0));
        subject.setCustomNameVisible(true);
        level.addFreshEntity(subject);
        WorkDisplay.show(subject, new ItemStack(Items.WOODEN_AXE));
        server.getPlayerList().getPlayers().getFirst().teleportTo(subject.getX(), subject.getY(), subject.getZ() - 2);
        server.setUsesAuthentication(false);
        server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"), PORT);
        LOG.info("LV_PAIR_READY {}", subject.getUUID());
    }
}
