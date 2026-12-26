package dev.livingvillages.resident.voice;

import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.diagnostics.ResidentDiagnostics.Severity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.action.ResidentActions;
import dev.livingvillages.resident.action.ResidentGestures;
import dev.livingvillages.resident.action.ResidentOrders;
import dev.livingvillages.resident.voice.ResidentVoicePackets.Readiness;
import dev.livingvillages.resident.voice.ResidentVoicePackets.SpeechEvent;
import dev.livingvillages.village.Plots;
import java.time.Duration;
import java.util.EnumMap;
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
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/// Проверяет адресата и порядок реплик на серверном потоке.
@EventBusSubscriber(modid = "livingvillages")
public final class ResidentVoiceConversations {
    private static final Map<ServerPlayer, Conversation> ACTIVE = new WeakHashMap<>();
    private static final Map<UUID, ServerPlayer> SPEAKERS = new HashMap<>();
    private static final Map<ServerPlayer, Long> NEXT_OPEN = new WeakHashMap<>();
    private static final Map<ServerPlayer, Readiness> CLIENTS = new WeakHashMap<>();
    private static final Map<ServerPlayer, ResidentGaze> GAZE = new WeakHashMap<>();
    private static final Map<ServerPlayer, EnumMap<SpeechEvent, Long>> CLIENT_DIAGNOSTICS = new WeakHashMap<>();
    private static final int MAX_CONTEXTS = 8;
    private static final long MIN_REQUEST_INTERVAL = Duration.ofMillis(450).toNanos();
    private static final long SILENCE = ResidentVoiceTarget.SILENCE_NANOS;
    private static final long TRANSCRIPT_TIMEOUT = Duration.ofSeconds(25).toNanos();
    private static final long MODEL_TIMEOUT = Duration.ofSeconds(15).toNanos();
    private static ResidentFunctionGemma model;
    private static ResidentVoiceConfig.Model configuration;
    private static Readiness journalModelStatus;

    private record Pending(int sequence, long deadline,
                           ResidentFunctionGemma model, Future<ResidentFunctionGemma.Decision> decision, ResidentGaze.Context gaze) {}
    private record Mark(ResidentVoicePackets.Volume volume, ResidentVoiceContext context) {}
    private record Response(int sequence, long gestureEndsAt) {}

    private static final class Conversation {
        private final UUID id;
        private final UUID resident;
        private final ServerLevel level;
        private long expiresAt;
        private long nextRequest;
        private long nextSpeech;
        private long nextCaptureJournal;
        private long nextRejectionJournal;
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
            close(player, "voice_disabled");
            if (CLIENTS.isEmpty()) stopModel();
        }
    }

    static void change(ServerPlayer player, ResidentVoicePackets.Conversation packet) {
        if (!packet.open()) {
            var current = ACTIVE.get(player);
            if (current != null && current.id.equals(packet.session())) close(player, "client_closed");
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
            && (speaker == null || speaker == player);
        if (accepted) {
            close(player, "recipient_changed");
            ACTIVE.put(player, new Conversation(packet.session(), packet.resident(), player.level()));
            SPEAKERS.put(packet.resident(), player);
            if (!ResidentOrders.active(resident)) resident.getNavigation().stop();
            ResidentDiagnostics.speech(player, resident, packet.session(), 0, Severity.INFO, "conversation_open", "");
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
        String reason = rejection(state, packet, resident, mark, now);
        if (reason != null) {
            if (now >= state.nextRejectionJournal && ResidentDiagnostics.enabled(state.level)) {
                state.nextRejectionJournal = now + Duration.ofSeconds(1).toNanos();
                ResidentDiagnostics.speech(player, resident, state.id, packet.phrase(), Severity.WARNING, "voice_line_rejected",
                    "line=" + packet.sequence() + " | reason=" + reason);
            }
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.lastSequence = packet.sequence();
        state.lastSubmittedPhrase = packet.phrase();
        state.nextRequest = now + MIN_REQUEST_INTERVAL;
        state.expiresAt = now + SILENCE;
        String shown = state.shown.isEmpty() ? "none" : BuiltInRegistries.ITEM.getKey(state.shown.getItem()).toString();
        ResidentDiagnostics.voiceInput(resident, player, state.id, packet.sequence(), packet.phrase(), packet.text(), mark.context);
        var decision = model == null ? null : model.submit(packet.text(), shown, state.foodDiscussed, mark.context);
        if (decision == null) {
            ResidentDiagnostics.voice(resident, state.level, state.id, packet.sequence(), "none", "model_unavailable_or_busy", Severity.WARNING, "");
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.pending = new Pending(packet.sequence(), now + MODEL_TIMEOUT, model, decision, mark.context.gaze());
        state.expiresAt = now + MODEL_TIMEOUT + SILENCE;
    }

    private static String rejection(Conversation state, ResidentVoicePackets.Line packet,
                                    Villager resident, Mark mark, long now) {
        if (resident == null) return "resident_unavailable";
        if (state.pending != null || state.response != null) return "previous_reply_pending";
        if (packet.sequence() <= state.lastSequence || packet.phrase() < state.lastSubmittedPhrase) return "out_of_order";
        if (now < state.nextRequest) return "rate_limit";
        if (mark == null) return "capture_not_accepted";
        if (packet.volume() != mark.volume.ordinal() || packet.text().isBlank()) return "invalid_line";
        return null;
    }

    static void phraseEnd(ServerPlayer player, ResidentVoicePackets.PhraseEnd packet) {
        var state = ACTIVE.get(player);
        if (state == null || !state.id.equals(packet.session()) || packet.phrase() <= state.lastPhrase) return;
        var volumes = ResidentVoicePackets.Volume.values();
        if (packet.volume() < 0 || packet.volume() >= volumes.length) return;
        var resident = target(player, state);
        var volume = volumes[packet.volume()];
        long now = System.nanoTime();
        if (resident == null) {
            if (now >= state.nextRejectionJournal && ResidentDiagnostics.enabled(state.level)) {
                state.nextRejectionJournal = now + Duration.ofSeconds(1).toNanos();
                ResidentDiagnostics.speech(player, resident, state.id, packet.phrase(), Severity.WARNING,
                    "phrase_rejected", "volume=" + volume + " | reason=resident_unavailable");
            }
            return;
        }
        var gaze = GAZE.get(player);
        var attention = gaze == null ? new ResidentGaze.Context(player.getArmorValue(), null, 0) : gaze.context(player, state.resident);
        var villageId = Worker.state(resident, state.level).getStringOr("village", "");
        var reputation = Plots.of(state.level).villages().reputation(villageId, player.getUUID());
        var context = new ResidentVoiceContext(attention, reputation);
        if (state.marks.size() >= MAX_CONTEXTS) state.marks.remove(state.marks.keySet().iterator().next());
        state.marks.put(packet.phrase(), new Mark(volume, context));
        state.lastPhrase = packet.phrase();
        state.expiresAt = Math.max(state.expiresAt, now + TRANSCRIPT_TIMEOUT);
        if (now >= state.nextCaptureJournal && ResidentDiagnostics.enabled(state.level)) {
            state.nextCaptureJournal = now + Duration.ofMillis(250).toNanos();
            ResidentDiagnostics.speech(player, resident, state.id, packet.phrase(), Severity.INFO,
                "phrase_captured", "volume=" + volume.name());
        }
    }

    static void diagnose(ServerPlayer player, ResidentVoicePackets.SpeechDiagnostic packet) {
        if (!ResidentVoiceConfig.serverEnabled() || !ResidentDiagnostics.enabled(player.level())) return;
        var event = packet.event();
        var state = ACTIVE.get(player);
        Villager resident = null;
        switch (event) {
            case READY, NOT_CONFIGURED, ENGINE_FAILED -> {
                if (packet.phrase() != 0 || packet.session().getMostSignificantBits() != 0
                    || packet.session().getLeastSignificantBits() != 0) return;
            }
            default -> {
                if (state == null || !state.id.equals(packet.session()) || packet.phrase() < 0 || packet.phrase() > state.lastPhrase) return;
                resident = target(player, state);
                if (resident == null) return;
            }
        }
        var next = CLIENT_DIAGNOSTICS.computeIfAbsent(player, ignored -> new EnumMap<>(SpeechEvent.class));
        long now = System.nanoTime();
        if (now < next.getOrDefault(event, now)) return;
        next.put(event, now + Duration.ofSeconds(1).toNanos());
        var severity = switch (event) {
            case READY -> Severity.INFO;
            case ENGINE_FAILED, MICROPHONE_FAILED, RECOGNITION_FAILED -> Severity.ERROR;
            default -> Severity.WARNING;
        };
        ResidentDiagnostics.speech(player, resident, resident == null ? null : state.id, packet.phrase(), severity,
            event.name().toLowerCase(java.util.Locale.ROOT), "source=client");
    }

    static void speech(ServerPlayer player, ResidentVoicePackets.Speech packet) {
        var state = ACTIVE.get(player);
        long now = System.nanoTime();
        if (state == null || !state.id.equals(packet.session()) || now < state.nextSpeech) return;
        state.nextSpeech = now + Duration.ofMillis(400).toNanos();
        var volumes = ResidentVoicePackets.Volume.values();
        if (packet.volume() < 0 || packet.volume() >= volumes.length) return;
        var resident = target(player, state);
        if (resident != null) {
            state.expiresAt = Math.max(state.expiresAt, now + SILENCE);
        }
    }

    /// Ищет игрока, который сейчас разговаривает с жителем.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @return Игрок активного сеанса или null.
    public static ServerPlayer listener(Villager worker, ServerLevel level) {
        var player = SPEAKERS.get(worker.getUUID());
        var state = player == null ? null : ACTIVE.get(player);
        return state != null && state.level == level && player.level() == level && player.isAlive()
            && ResidentVoiceTarget.available(player, worker) && ResidentVoiceConfig.serverEnabled()
            && !ResidentOrders.active(worker) && System.nanoTime() < state.expiresAt ? player : null;
    }

    /// Прерывает голосовой разговор указанного игрока.
    /// @param player Игрок, для которого выполняется операция.
    public static void interrupt(ServerPlayer player) {
        var state = ACTIVE.get(player);
        if (state == null) return;
        close(player, "resident_interrupted");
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
            String reason = CLIENTS.get(player) != Readiness.READY ? "model_unavailable"
                : System.nanoTime() >= state.expiresAt ? "silence_timeout" : "resident_unavailable";
            close(player, reason);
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
        if (pending.model != model || System.nanoTime() >= pending.deadline) {
            pending.model.cancel(pending.decision);
            state.pending = null;
            String reason = pending.model != model ? "model_changed" : "model_timeout";
            ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, "none", reason, Severity.WARNING, "");
            reply(player, state.id, pending.sequence, false, 0);
            return;
        }
        if (!pending.decision.isDone()) return;
        state.pending = null;
        if (pending.decision.state() != Future.State.SUCCESS) {
            var failed = pending.decision.state() == Future.State.FAILED;
            ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, "none", failed ? "model_error" : "model_cancelled",
                failed ? Severity.ERROR : Severity.WARNING, failed ? ResidentDiagnostics.exception(pending.decision.exceptionNow()) : "");
            reply(player, state.id, pending.sequence, false, 0);
            return;
        }
        var decision = pending.decision.resultNow();
        var intent = decision.intent();
        var command = decision.command();
        String name = intent == ResidentVoiceActions.Intent.COMMAND ? command.action().tool : intent.name();
        String timing = "elapsed_ms=" + Duration.ofNanos(System.nanoTime() - (pending.deadline - MODEL_TIMEOUT)).toMillis();
        if (command != null) {
            timing += " | requested=" + command.action().tool;
            if (command.speaker()) timing += " | target=speaker";
            if (command.item() != null) timing += " | requested_item=" + command.item();
            if (command.size() != null) timing += " | area_size=" + command.size();
            if (command.action() == ResidentVoiceCommand.Action.FOLLOW || command.action() == ResidentVoiceCommand.Action.PROTECT)
                timing += " | duration_ticks=" + command.ticks();
        }
        if (!decision.validToolCall()) timing += " | model_reason=invalid_tool_call";
        var severity = decision.validToolCall() ? Severity.INFO : Severity.WARNING;
        if (intent == ResidentVoiceActions.Intent.CHECK_FOOD || intent == ResidentVoiceActions.Intent.SHOW_FOOD
            || intent == ResidentVoiceActions.Intent.REQUEST_FOOD) state.foodDiscussed = true;
        boolean gesture;
        String outcome;
        if (intent == ResidentVoiceActions.Intent.COMMAND) {
            var result = ResidentVoiceOrders.execute(command, resident, player, pending.gaze);
            if (result.endConversation()) {
                ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, name, "command_accepted", severity, timing);
                close(player, "command_accepted");
                reply(player, state.id, -1, true, 0);
                return;
            }
            if (result.refusal() == null) {
                gesture = result.gesture();
                outcome = "command_executed";
            } else {
                gesture = ResidentActions.disagree(resident);
                outcome = "command_refused";
                timing += " | reason=" + result.refusal();
                severity = Severity.WARNING;
            }
        } else if (intent == ResidentVoiceActions.Intent.REQUEST_FOOD) {
            String refused = ResidentVoiceActions.tryGiveShownFood(resident, player, state.shown);
            boolean given = refused == null;
            timing += given ? " | item=" + BuiltInRegistries.ITEM.getKey(state.shown.getItem()) : " | reason=" + refused;
            state.shown = ItemStack.EMPTY;
            gesture = given ? ResidentActions.agree(resident) : ResidentActions.disagree(resident);
            outcome = given ? "food_given" : "gift_refused";
        } else if (intent == ResidentVoiceActions.Intent.SHOW_FOOD) {
            state.shown = ResidentVoiceActions.showFood(resident);
            if (!state.shown.isEmpty()) timing += " | item=" + BuiltInRegistries.ITEM.getKey(state.shown.getItem());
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
        ResidentDiagnostics.voice(resident, state.level, state.id, pending.sequence, name, outcome, severity, timing);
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
        if (ResidentDiagnostics.enabled(player.level())) {
            if (journalModelStatus != status) {
                journalModelStatus = status;
                String detail = status == Readiness.FAILED ? model == null ? "reason=model_not_configured" : model.failureDetail() : "";
                ResidentDiagnostics.model(player.level(), status == Readiness.FAILED ? Severity.ERROR : Severity.INFO,
                    "model_" + status.name().toLowerCase(java.util.Locale.ROOT), detail);
            }
        } else journalModelStatus = null;
        var previous = CLIENTS.put(player, status);
        if (previous != status) PacketDistributor.sendToPlayer(player, new ResidentVoicePackets.ModelStatus(status));
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            close(player, "player_logged_out");
            CLIENTS.remove(player);
            GAZE.remove(player);
            NEXT_OPEN.remove(player);
            CLIENT_DIAGNOSTICS.remove(player);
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
        CLIENT_DIAGNOSTICS.clear();
        stopModel();
    }

    private static void close(ServerPlayer player, String reason) {
        var state = ACTIVE.remove(player);
        if (state == null) return;
        SPEAKERS.remove(state.resident, player);
        var resident = state.level.getEntity(state.resident) instanceof Villager worker ? worker : null;
        ResidentDiagnostics.speech(player, resident, state.id, 0, Severity.INFO, "conversation_closed", "reason=" + reason);
        if (state.pending != null) {
            state.pending.model.cancel(state.pending.decision);
            if (resident != null) {
                ResidentDiagnostics.voice(resident, state.level, state.id, state.pending.sequence, "none", "conversation_closed",
                    Severity.INFO, "reason=" + reason);
            }
        }
    }

    private static void stopModel() {
        if (model != null) model.close();
        model = null;
        configuration = null;
        journalModelStatus = null;
    }

    private static void reply(ServerPlayer player, UUID session, int sequence, boolean accepted, int gestureTicks) {
        PacketDistributor.sendToPlayer(player, new ResidentVoicePackets.Reply(session, sequence, accepted, gestureTicks));
    }
}
