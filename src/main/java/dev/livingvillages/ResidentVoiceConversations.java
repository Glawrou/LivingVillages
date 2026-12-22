package dev.livingvillages;

import dev.livingvillages.ResidentVoicePackets.Readiness;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.Future;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Проверяет адресата и порядок реплик на серверном потоке. */
@EventBusSubscriber(modid = "livingvillages")
final class ResidentVoiceConversations {
    private static final Map<ServerPlayer, Conversation> ACTIVE = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> NEXT_OPEN = new WeakHashMap<>();
    private static final Map<ServerPlayer, Readiness> CLIENTS = new WeakHashMap<>();
    private static final int MIN_REQUEST_TICKS = 10;
    private static final int SESSION_EXPIRY_TICKS = 20 * 75;
    private static final long MODEL_TIMEOUT = Duration.ofSeconds(15).toNanos();
    private static ResidentFunctionGemma model;
    private static ResidentVoiceConfig.Model configuration;

    private record Pending(int sequence, ResidentVoicePackets.Volume volume, long deadline,
                           ResidentFunctionGemma model, Future<ResidentVoiceActions.Intent> decision) {}
    private record Response(int sequence, long gestureEndsAt) {}

    private static final class Conversation {
        private final UUID id;
        private final UUID resident;
        private final ServerLevel level;
        private long expiresAt;
        private long nextRequest;
        private int lastSequence;
        private ItemStack shown = ItemStack.EMPTY;
        private Pending pending;
        private Response response;

        private Conversation(UUID id, UUID resident, ServerLevel level) {
            this.id = id;
            this.resident = resident;
            this.level = level;
            this.expiresAt = level.getGameTime() + SESSION_EXPIRY_TICKS;
        }
    }

    private ResidentVoiceConversations() {}

    static void availability(ServerPlayer player, boolean enabled) {
        if (enabled) {
            CLIENTS.put(player, null);
            refreshModel(player);
        } else {
            CLIENTS.remove(player);
            close(player);
            if (CLIENTS.isEmpty()) stopModel();
        }
    }

    static void change(ServerPlayer player, ResidentVoicePackets.Conversation packet) {
        if (!packet.open()) {
            var current = ACTIVE.get(player);
            if (current != null && current.id.equals(packet.session())) close(player);
            return;
        }
        long now = player.level().getGameTime();
        if (CLIENTS.get(player) != Readiness.READY || !ResidentVoiceConfig.serverEnabled()
            || now < NEXT_OPEN.getOrDefault(player, now)) {
            reply(player, packet.session(), 0, false, 0);
            return;
        }
        NEXT_OPEN.put(player, now + 4);
        var resident = ResidentVoiceTarget.lookingAt(player);
        boolean accepted = resident != null && resident.getUUID().equals(packet.resident());
        if (accepted) {
            close(player);
            ACTIVE.put(player, new Conversation(packet.session(), packet.resident(), player.level()));
        }
        reply(player, packet.session(), 0, accepted, 0);
    }

    static void receive(ServerPlayer player, ResidentVoicePackets.Line packet) {
        var state = ACTIVE.get(player);
        if (state == null || !state.id.equals(packet.session()) || !state.resident.equals(packet.resident())) {
            reply(player, packet.session(), packet.sequence(), false, 0);
            return;
        }
        long now = player.level().getGameTime();
        var volumes = ResidentVoicePackets.Volume.values();
        var resident = target(player, state);
        if (resident == null || state.pending != null || state.response != null
            || packet.sequence() <= state.lastSequence || now < state.nextRequest
            || packet.volume() < 0 || packet.volume() >= volumes.length || packet.text().isBlank()
            || player.distanceToSqr(resident) > volumes[packet.volume()].rangeSquared()) {
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.lastSequence = packet.sequence();
        state.nextRequest = now + MIN_REQUEST_TICKS;
        state.expiresAt = now + SESSION_EXPIRY_TICKS;
        String shown = state.shown.isEmpty() ? "none" : BuiltInRegistries.ITEM.getKey(state.shown.getItem()).toString();
        var decision = model == null ? null : model.submit(packet.text(), shown);
        if (decision == null) {
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.pending = new Pending(packet.sequence(), volumes[packet.volume()], System.nanoTime() + MODEL_TIMEOUT, model, decision);
    }

    private static Villager target(ServerPlayer player, Conversation state) {
        if (!ResidentVoiceConfig.serverEnabled() || player.level() != state.level
            || state.expiresAt <= state.level.getGameTime()) return null;
        var resident = ResidentVoiceTarget.lookingAt(player);
        return resident != null && state.resident.equals(resident.getUUID()) ? resident : null;
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (CLIENTS.containsKey(player)) refreshModel(player);
        var state = ACTIVE.get(player);
        if (state == null) return;
        var resident = target(player, state);
        if (resident == null || CLIENTS.get(player) != Readiness.READY) {
            close(player);
            reply(player, state.id, -1, false, 0);
        } else if (state.pending != null) {
            finish(player, state, resident);
        } else if (state.response != null && state.response.gestureEndsAt <= state.level.getGameTime()) {
            reply(player, state.id, state.response.sequence, true, 0);
            state.response = null;
        }
    }

    private static void finish(ServerPlayer player, Conversation state, Villager resident) {
        var pending = state.pending;
        if (pending.model != model || System.nanoTime() >= pending.deadline
            || player.distanceToSqr(resident) > pending.volume.rangeSquared()) {
            pending.model.cancel(pending.decision);
            state.pending = null;
            reply(player, state.id, pending.sequence, false, 0);
            return;
        }
        if (!pending.decision.isDone()) return;
        state.pending = null;
        if (pending.decision.state() != Future.State.SUCCESS) {
            reply(player, state.id, pending.sequence, false, 0);
            return;
        }
        var intent = pending.decision.resultNow();
        boolean gesture;
        if (intent == ResidentVoiceActions.Intent.REQUEST_FOOD) {
            boolean given = ResidentVoiceActions.giveShownFood(resident, player, state.shown);
            state.shown = ItemStack.EMPTY;
            gesture = given ? ResidentActions.agree(resident) : ResidentActions.disagree(resident);
        } else {
            gesture = ResidentVoiceActions.react(resident, intent);
            if (intent == ResidentVoiceActions.Intent.SHOW_FOOD) {
                var displayed = resident.getMainHandItem();
                state.shown = displayed.has(DataComponents.FOOD)
                    ? displayed.copyWithCount(1) : ItemStack.EMPTY;
            }
        }
        if (gesture) state.response = new Response(pending.sequence, state.level.getGameTime() + ResidentGestures.DURATION);
        else reply(player, state.id, pending.sequence, true, 0);
    }

    private static void refreshModel(ServerPlayer player) {
        var status = Readiness.DISABLED;
        if (ResidentVoiceConfig.serverEnabled()) {
            var settings = ResidentVoiceConfig.model();
            if (!settings.equals(configuration)) {
                stopModel();
                configuration = settings;
                if (settings.configured()) model = new ResidentFunctionGemma(settings);
            }
            if (model == null || model.failed()) status = Readiness.FAILED;
            else status = model.ready() ? Readiness.READY : Readiness.WARMING;
        } else if (configuration != null) stopModel();
        var previous = CLIENTS.put(player, status);
        if (previous != status) PacketDistributor.sendToPlayer(player, new ResidentVoicePackets.ModelStatus(status));
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            close(player);
            CLIENTS.remove(player);
            NEXT_OPEN.remove(player);
            if (CLIENTS.isEmpty()) stopModel();
        }
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) {
        for (var state : ACTIVE.values()) {
            if (state.pending != null) state.pending.model.cancel(state.pending.decision);
        }
        ACTIVE.clear();
        CLIENTS.clear();
        NEXT_OPEN.clear();
        stopModel();
    }

    private static void close(ServerPlayer player) {
        var state = ACTIVE.remove(player);
        if (state != null && state.pending != null) state.pending.model.cancel(state.pending.decision);
    }

    private static void stopModel() {
        if (model != null) model.close();
        model = null;
        configuration = null;
    }

    private static void reply(ServerPlayer player, UUID session, int sequence, boolean accepted, int gestureTicks) {
        PacketDistributor.sendToPlayer(player, new ResidentVoicePackets.Reply(session, sequence, accepted, gestureTicks));
    }
}
