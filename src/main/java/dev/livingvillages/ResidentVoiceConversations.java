package dev.livingvillages;

import dev.livingvillages.ResidentVoicePackets.Readiness;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.Future;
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
    private static final Map<UUID, ServerPlayer> SPEAKERS = new HashMap<>();
    private static final Map<ServerPlayer, Long> NEXT_OPEN = new WeakHashMap<>();
    private static final Map<ServerPlayer, Readiness> CLIENTS = new WeakHashMap<>();
    private static final Map<ServerPlayer, ResidentGaze> GAZE = new WeakHashMap<>();
    private static final int MAX_CONTEXTS = 8;
    private static final long MIN_REQUEST_INTERVAL = Duration.ofMillis(450).toNanos();
    private static final long SILENCE = Duration.ofSeconds(30).toNanos();
    private static final long MODEL_TIMEOUT = Duration.ofSeconds(15).toNanos();
    private static ResidentFunctionGemma model;
    private static ResidentVoiceConfig.Model configuration;

    private record Pending(int sequence, ResidentVoicePackets.Volume volume, long deadline,
                           ResidentFunctionGemma model, Future<ResidentVoiceActions.Intent> decision, ResidentGaze.Context gaze) {}
    private record Mark(ResidentVoicePackets.Volume volume, ResidentVoiceContext context) {}
    private record Response(int sequence, long gestureEndsAt) {}

    private static final class Conversation {
        private final UUID id;
        private final UUID resident;
        private final ServerLevel level;
        private long expiresAt;
        private long nextRequest;
        private long nextSpeech;
        private int lastSequence;
        private int lastPhrase;
        private int lastSubmittedPhrase;
        private final Map<Integer, Mark> marks = new LinkedHashMap<>();
        private ItemStack shown = ItemStack.EMPTY;
        private boolean foodDiscussed;
        private Pending pending;
        private Response response;

        private Conversation(UUID id, UUID resident, ServerLevel level) {
            this.id = id;
            this.resident = resident;
            this.level = level;
            this.expiresAt = System.nanoTime() + SILENCE;
        }
    }

    private ResidentVoiceConversations() {}

    static void availability(ServerPlayer player, boolean enabled) {
        if (enabled) {
            CLIENTS.put(player, null);
            refreshModel(player);
        } else {
            CLIENTS.remove(player);
            GAZE.remove(player);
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
        var speaker = SPEAKERS.get(packet.resident());
        boolean accepted = resident != null && resident.getUUID().equals(packet.resident())
            && (speaker == null || speaker == player) && !ResidentOrders.active(resident);
        if (accepted) {
            close(player);
            ACTIVE.put(player, new Conversation(packet.session(), packet.resident(), player.level()));
            SPEAKERS.put(packet.resident(), player);
            resident.getNavigation().stop();
        }
        reply(player, packet.session(), 0, accepted, 0);
    }

    static void receive(ServerPlayer player, ResidentVoicePackets.Line packet) {
        var state = ACTIVE.get(player);
        if (state == null || !state.id.equals(packet.session()) || !state.resident.equals(packet.resident())) {
            reply(player, packet.session(), packet.sequence(), false, 0);
            return;
        }
        long now = System.nanoTime();
        var mark = state.marks.get(packet.phrase());
        var resident = target(player, state);
        if (resident == null || state.pending != null || state.response != null
            || packet.sequence() <= state.lastSequence || now < state.nextRequest
            || mark == null || packet.phrase() < state.lastSubmittedPhrase
            || packet.volume() != mark.volume.ordinal() || packet.text().isBlank()
            || player.distanceToSqr(resident) > mark.volume.rangeSquared()) {
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.lastSequence = packet.sequence();
        state.lastSubmittedPhrase = packet.phrase();
        state.nextRequest = now + MIN_REQUEST_INTERVAL;
        state.expiresAt = now + SILENCE;
        String shown = state.shown.isEmpty() ? "none" : BuiltInRegistries.ITEM.getKey(state.shown.getItem()).toString();
        ResidentDiagnostics.voiceInput(resident, state.level, state.id, packet.sequence(), packet.text(), mark.context);
        var decision = model == null ? null : model.submit(packet.text(), shown, state.foodDiscussed, mark.context);
        if (decision == null) {
            ResidentDiagnostics.voice(resident, state.level, state.id, packet.sequence(), "none", "model_unavailable_or_busy");
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.pending = new Pending(packet.sequence(), mark.volume, now + MODEL_TIMEOUT, model, decision, mark.context.gaze());
    }

    static void phraseEnd(ServerPlayer player, ResidentVoicePackets.PhraseEnd packet) {
        var state = ACTIVE.get(player);
        if (state == null || !state.id.equals(packet.session()) || packet.phrase() <= state.lastPhrase) return;
        var volumes = ResidentVoicePackets.Volume.values();
        if (packet.volume() < 0 || packet.volume() >= volumes.length) return;
        var resident = target(player, state);
        var volume = volumes[packet.volume()];
        if (resident == null || player.distanceToSqr(resident) > volume.rangeSquared()) return;
        var gaze = GAZE.get(player);
        var attention = gaze == null ? new ResidentGaze.Context(player.getArmorValue(), null, 0) : gaze.context(player, state.resident);
        var villageId = Worker.state(resident, state.level).getStringOr("village", "");
        var reputation = Plots.of(state.level).villages().reputation(villageId, player.getUUID());
        var context = new ResidentVoiceContext(attention, reputation);
        if (state.marks.size() >= MAX_CONTEXTS) state.marks.remove(state.marks.keySet().iterator().next());
        state.marks.put(packet.phrase(), new Mark(volume, context));
        state.lastPhrase = packet.phrase();
        state.expiresAt = System.nanoTime() + SILENCE;
    }

    static void speech(ServerPlayer player, ResidentVoicePackets.Speech packet) {
        var state = ACTIVE.get(player);
        long now = System.nanoTime();
        if (state == null || !state.id.equals(packet.session()) || now < state.nextSpeech) return;
        state.nextSpeech = now + Duration.ofMillis(400).toNanos();
        var volumes = ResidentVoicePackets.Volume.values();
        if (packet.volume() < 0 || packet.volume() >= volumes.length) return;
        var resident = target(player, state);
        if (resident != null && player.distanceToSqr(resident) <= volumes[packet.volume()].rangeSquared()) {
            state.expiresAt = now + SILENCE;
        }
    }

    static ServerPlayer listener(Villager worker, ServerLevel level) {
        var player = SPEAKERS.get(worker.getUUID());
        var state = player == null ? null : ACTIVE.get(player);
        return state != null && state.level == level && player.level() == level && player.isAlive()
            && !worker.isSleeping() && !worker.isTrading() && ResidentVoiceConfig.serverEnabled()
            && System.nanoTime() < state.expiresAt ? player : null;
    }

    static void interrupt(ServerPlayer player) {
        var state = ACTIVE.get(player);
        if (state == null) return;
        close(player);
        reply(player, state.id, -1, false, 0);
    }

    private static Villager target(ServerPlayer player, Conversation state) {
        if (!ResidentVoiceConfig.serverEnabled() || player.level() != state.level
            || state.expiresAt <= System.nanoTime()) return null;
        return state.level.getEntity(state.resident) instanceof Villager resident && ResidentVoiceTarget.available(player, resident)
            ? resident : null;
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (CLIENTS.containsKey(player)) refreshModel(player);
        if (CLIENTS.get(player) == Readiness.READY) GAZE.computeIfAbsent(player, ignored -> new ResidentGaze()).observe(player);
        else GAZE.remove(player);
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
            state.expiresAt = System.nanoTime() + SILENCE;
        }
    }

    private static void finish(ServerPlayer player, Conversation state, Villager resident) {
        var pending = state.pending;
        if (pending.model != model || System.nanoTime() >= pending.deadline
            || player.distanceToSqr(resident) > pending.volume.rangeSquared()) {
            pending.model.cancel(pending.decision);
            state.pending = null;
            ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, "none", "cancelled_or_out_of_range");
            reply(player, state.id, pending.sequence, false, 0);
            return;
        }
        if (!pending.decision.isDone()) return;
        state.pending = null;
        if (pending.decision.state() != Future.State.SUCCESS) {
            ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, "none", "model_error");
            reply(player, state.id, pending.sequence, false, 0);
            return;
        }
        var intent = pending.decision.resultNow();
        if (intent == ResidentVoiceActions.Intent.CHECK_FOOD || intent == ResidentVoiceActions.Intent.SHOW_FOOD
            || intent == ResidentVoiceActions.Intent.REQUEST_FOOD) state.foodDiscussed = true;
        boolean gesture;
        String outcome;
        if (intent == ResidentVoiceActions.Intent.BREAK_TARGET || intent == ResidentVoiceActions.Intent.FELL_TARGET) {
            boolean started = ResidentVoiceActions.workAtGaze(resident, player, pending.gaze, intent);
            if (started) {
                ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, intent.name(), "work_started");
                close(player);
                reply(player, state.id, -1, true, 0);
                return;
            }
            gesture = ResidentActions.disagree(resident);
            outcome = "target_refused";
        } else if (intent == ResidentVoiceActions.Intent.REQUEST_FOOD) {
            boolean given = ResidentVoiceActions.giveShownFood(resident, player, state.shown);
            state.shown = ItemStack.EMPTY;
            gesture = given ? ResidentActions.agree(resident) : ResidentActions.disagree(resident);
            outcome = given ? "food_given" : "gift_refused";
        } else if (intent == ResidentVoiceActions.Intent.SHOW_FOOD) {
            state.shown = ResidentVoiceActions.showFood(resident);
            gesture = state.shown.isEmpty() && ResidentActions.disagree(resident);
            outcome = state.shown.isEmpty() ? "nothing_shown" : "food_shown";
        } else if (intent == ResidentVoiceActions.Intent.CHECK_FOOD) {
            boolean food = ResidentVoiceActions.hasFood(resident);
            gesture = food ? ResidentActions.agree(resident) : ResidentActions.disagree(resident);
            outcome = food ? "nodded_has_food" : "refused_no_food";
        } else {
            gesture = ResidentVoiceActions.react(resident, intent);
            outcome = gesture ? intent == ResidentVoiceActions.Intent.REFUSE ? "refused" : "nodded" : "ignored";
        }
        ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, intent.name(), outcome);
        if (gesture) state.response = new Response(pending.sequence, state.level.getGameTime() + ResidentGestures.DURATION);
        else {
            state.expiresAt = System.nanoTime() + SILENCE;
            reply(player, state.id, pending.sequence, true, 0);
        }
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
            GAZE.remove(player);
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
        SPEAKERS.clear();
        CLIENTS.clear();
        GAZE.clear();
        NEXT_OPEN.clear();
        stopModel();
    }

    private static void close(ServerPlayer player) {
        var state = ACTIVE.remove(player);
        if (state == null) return;
        SPEAKERS.remove(state.resident, player);
        if (state.pending != null) {
            state.pending.model.cancel(state.pending.decision);
            if (state.level.getEntity(state.resident) instanceof Villager resident) {
                ResidentDiagnostics.voice(resident, state.level, state.id, state.pending.sequence, "none", "conversation_closed");
            }
        }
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
