package dev.livingvillages.client.voice;

import com.mojang.logging.LogUtils;
import dev.livingvillages.diagnostics.ResidentDiagnosticsConfig;
import dev.livingvillages.resident.voice.ResidentVoiceConfig;
import dev.livingvillages.resident.voice.ResidentVoicePackets;
import dev.livingvillages.resident.voice.ResidentVoicePackets.SpeechEvent;
import dev.livingvillages.resident.voice.ResidentVoiceTarget;
import java.text.BreakIterator;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/// Ведёт голосовую сессию от выбора жителя до получения серверного ответа.
@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class ResidentVoiceClient {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final UUID NO_SESSION = new UUID(0, 0);
    private static final long SILENCE = ResidentVoiceTarget.SILENCE_NANOS;
    private static final long HANDSHAKE_TIMEOUT = Duration.ofSeconds(4).toNanos();
    private static final long OPEN_RETRY_DELAY = Duration.ofMillis(250).toNanos();
    private static final long REPLY_TIMEOUT = Duration.ofSeconds(20).toNanos();
    private static final long SPEECH_INTERVAL = Duration.ofMillis(650).toNanos();
    private static final int MAX_SENTENCES = 8;
    private static final int MAX_CAPTURED = 3;
    private static final long LINE_INTERVAL = Duration.ofMillis(550).toNanos();
    private static final long MAX_CAPTURE_DELAY = Duration.ofSeconds(2).toNanos();
    private static final boolean SHOW_TIMING = Boolean.getBoolean("livingvillages.voice.timing");
    private static final ResidentVoiceClient CLIENT = new ResidentVoiceClient();

    private enum Phase {
        /// Ожидает открытия сеанса.
        OPENING,
        /// Записывает речь игрока.
        LISTENING,
        /// Распознаёт записанную фразу.
        RECOGNIZING,
        /// Ожидает ответ жителя.
        WAITING_REPLY,
        /// Ожидает следующую реплику.
        WAITING_NEXT
    }
    private record Captured(int number, ResidentMicrophone.Phrase audio) {}

    private static final class Conversation {
        private final UUID id = UUID.randomUUID();
        private final UUID resident;
        private final Villager recipient;
        private Phase phase = Phase.OPENING;
        private long deadline = System.nanoTime() + HANDSHAKE_TIMEOUT;
        private ResidentMicrophone microphone;
        private Future<String> transcript;
        private ResidentVoicePackets.Volume volume;
        private int sequence;
        private long speechEndedAt;
        private long nextSpeech;
        private long nextLine;
        private int lastCapture;
        private int recognizing;
        private UUID switchTo;
        private long switchSince;
        private final ArrayDeque<String> sentences = new ArrayDeque<>();
        private final ArrayDeque<Captured> captured = new ArrayDeque<>();

        private Conversation(Villager resident) { this.recipient = resident; this.resident = resident.getUUID(); }
    }

    private ClientLevel level;
    private ResidentVoiceConfig.Input input;
    private LocalWhisper whisper;
    private Conversation active;
    private UUID blocked;
    private UUID rejected;
    private long nextOpen;
    private String status;
    private long lastResponseMillis = -1;
    private boolean announced;
    private ResidentVoicePackets.Readiness modelStatus;
    private SpeechEvent engineReport;

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(ResidentVoicePackets.Reply.ID, (reply, context) -> CLIENT.reply(reply));
        event.register(ResidentVoicePackets.ModelStatus.ID, (packet, context) -> {
            if (CLIENT.announced) CLIENT.modelStatus = packet.readiness();
        });
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) { CLIENT.update(Minecraft.getInstance()); }

    @SubscribeEvent
    static void logout(ClientPlayerNetworkEvent.LoggingOut event) { CLIENT.disable(false); }

    @SubscribeEvent
    static void shutdown(GameShuttingDownEvent event) { CLIENT.disable(false); }

    @SubscribeEvent
    static void hud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.parse("livingvillages:voice"), (graphics, delta) -> {
            var label = CLIENT.label();
            if (label == null) return;
            var font = Minecraft.getInstance().font;
            graphics.text(font, label, (graphics.guiWidth() - font.width(label)) / 2, 8, 0xffffffff, true);
        });
    }

    private void update(Minecraft game) {
        if (!available(game)) {
            disable(true);
            return;
        }
        if (level != game.level) {
            close(true);
            level = game.level;
            blocked = null;
            rejected = null;
        }
        var settings = ResidentVoiceConfig.input();
        if (!settings.equals(input)) {
            disable(true);
            level = game.level;
            input = settings;
            if (input.configured()) {
                whisper = new LocalWhisper(input);
                sendAvailability(true);
            }
        }
        if (whisper == null || whisper.failed()) {
            reportEngine(whisper == null ? SpeechEvent.NOT_CONFIGURED : SpeechEvent.ENGINE_FAILED);
            close(true);
            status = "unavailable";
            return;
        }
        if (whisper.ready()) reportEngine(SpeechEvent.READY);
        if (!whisper.ready() || modelStatus == null || modelStatus == ResidentVoicePackets.Readiness.WARMING) {
            close(true);
            status = "warming";
            return;
        }
        if (modelStatus != ResidentVoicePackets.Readiness.READY) {
            close(true);
            status = modelStatus == ResidentVoicePackets.Readiness.DISABLED ? "server_disabled" : "server_model_error";
            return;
        }
        if ("warming".equals(status) || "server_disabled".equals(status) || "server_model_error".equals(status)) status = null;
        var target = game.gui.screen() == null ? ResidentVoiceTarget.lookingAt(game.player) : null;
        var resident = target == null ? null : target.getUUID();
        if (blocked != null && !blocked.equals(resident)) blocked = null;
        if (rejected != null && !rejected.equals(resident)) rejected = null;
        if (active != null && (game.gui.screen() != null || !ResidentVoiceTarget.available(game.player, active.recipient)
            || switchingTo(resident))) close(true);
        if (active == null) {
            if (resident != null && !resident.equals(blocked)
                && (rejected == null || System.nanoTime() - nextOpen >= 0)) open(target);
            return;
        }
        if (active.microphone != null && active.microphone.failed()) {
            report(SpeechEvent.MICROPHONE_FAILED, active.id, 0);
            blocked = active.resident;
            close(true);
            status = "microphone_error";
            return;
        }
        signalSpeech();
        capture();
        if (active.phase == Phase.LISTENING) {
            listen();
        } else if (System.nanoTime() - active.deadline >= 0) {
            if (active.phase == Phase.RECOGNIZING) report(SpeechEvent.RECOGNITION_TIMEOUT, active.id, active.recognizing);
            blocked = active.resident;
            close(true);
        } else if (active.phase == Phase.RECOGNIZING) sendTranscript();
        else if (active.phase == Phase.WAITING_NEXT && System.nanoTime() >= active.nextLine) sendNextSentence();
    }

    private boolean switchingTo(UUID resident) {
        if (resident == null || active.resident.equals(resident)) {
            active.switchTo = null;
            return false;
        }
        long now = System.nanoTime();
        if (active.phase != Phase.LISTENING || active.microphone.hasSpeechBefore(now) || !active.captured.isEmpty()) {
            if (active.phase != Phase.OPENING) active.switchSince = now;
            return false;
        }
        if (!resident.equals(active.switchTo)) {
            active.switchTo = resident;
            active.switchSince = now;
        }
        return now - active.switchSince >= Duration.ofSeconds(1).toNanos();
    }

    private static boolean available(Minecraft game) {
        return game.player != null && game.level != null && game.getConnection() != null
            && ResidentVoiceConfig.clientEnabled() && ResidentVoiceConfig.serverEnabled()
            && NetworkRegistry.hasChannel(game.getConnection(), ResidentVoicePackets.Availability.ID.id())
            && NetworkRegistry.hasChannel(game.getConnection(), ResidentVoicePackets.PhraseEnd.ID.id());
    }

    private void open(Villager resident) {
        active = new Conversation(resident);
        status = null;
        ClientPacketDistributor.sendToServer(new ResidentVoicePackets.Conversation(active.id, active.resident, true));
    }

    private void capture() {
        if (active.microphone == null) return;
        var phrase = active.microphone.takePhrase();
        if (phrase == null) return;
        if (active.captured.size() >= MAX_CAPTURED || System.nanoTime() - phrase.endedAt() > MAX_CAPTURE_DELAY) {
            report(SpeechEvent.CAPTURE_DROPPED, active.id, 0);
            return;
        }
        if (active.phase == Phase.LISTENING && phrase.startedAt() - active.deadline >= 0) return;
        var captured = new Captured(++active.lastCapture, phrase);
        active.captured.addLast(captured);
        ClientPacketDistributor.sendToServer(new ResidentVoicePackets.PhraseEnd(active.id, captured.number(), phrase.volume().ordinal()));
    }

    private void listen() {
        var captured = active.captured.pollFirst();
        if (captured == null) {
            if (System.nanoTime() - active.deadline >= 0 && !active.microphone.hasSpeechBefore(active.deadline)) {
                blocked = active.resident;
                close(true);
            }
            return;
        }
        active.phase = Phase.RECOGNIZING;
        var phrase = captured.audio();
        active.recognizing = captured.number();
        active.deadline = System.nanoTime() + REPLY_TIMEOUT;
        active.speechEndedAt = phrase.endedAt();
        active.volume = phrase.volume();
        active.transcript = whisper.recognize(phrase.pcm());
    }

    private void signalSpeech() {
        if (active.microphone == null) return;
        long now = System.nanoTime();
        if (now < active.nextSpeech) return;
        if (active.phase == Phase.LISTENING && now - active.deadline >= 0
            && !active.microphone.hasSpeechBefore(active.deadline)) return;
        var volume = active.microphone.speechVolume();
        if (volume != null) {
            active.nextSpeech = now + SPEECH_INTERVAL;
            if (active.phase == Phase.LISTENING) active.deadline = now + SILENCE;
            ClientPacketDistributor.sendToServer(new ResidentVoicePackets.Speech(active.id, volume.ordinal()));
        }
    }

    private void sendTranscript() {
        if (!active.transcript.isDone()) return;
        if (active.transcript.state() != Future.State.SUCCESS) {
            if (active.transcript.state() == Future.State.FAILED) {
                LOG.error("[Speech recognition] recognition_failed | session={} | phrase={}",
                    active.id, active.recognizing, active.transcript.exceptionNow());
                report(SpeechEvent.RECOGNITION_FAILED, active.id, active.recognizing);
            }
            blocked = active.resident;
            close(true);
            status = "unavailable";
            return;
        }
        String text = active.transcript.resultNow();
        active.transcript = null;
        var iterator = BreakIterator.getSentenceInstance(Locale.ENGLISH);
        iterator.setText(text);
        for (int start = iterator.first(), end = iterator.next(); end != BreakIterator.DONE && active.sentences.size() < MAX_SENTENCES;
             start = end, end = iterator.next()) {
            var sentence = text.substring(start, end).strip();
            if (!sentence.isBlank() && !(sentence.startsWith("[") && sentence.endsWith("]"))
                && !sentence.equalsIgnoreCase(active.sentences.peekLast())) active.sentences.addLast(sentence);
        }
        if (active.sentences.isEmpty()) report(SpeechEvent.EMPTY_TRANSCRIPT, active.id, active.recognizing);
        sendNextSentence();
    }

    private void sendNextSentence() {
        long now = System.nanoTime();
        if (!active.sentences.isEmpty() && now < active.nextLine) {
            active.phase = Phase.WAITING_NEXT;
            active.deadline = now + REPLY_TIMEOUT;
            return;
        }
        String text = active.sentences.pollFirst();
        if (text == null) {
            listenAgain();
            return;
        }
        active.sequence++;
        active.nextLine = now + LINE_INTERVAL;
        active.phase = Phase.WAITING_REPLY;
        active.deadline = System.nanoTime() + REPLY_TIMEOUT;
        ClientPacketDistributor.sendToServer(new ResidentVoicePackets.Line(active.id, active.resident,
            active.sequence, active.recognizing, active.volume.ordinal(), text));
    }

    private void reply(ResidentVoicePackets.Reply reply) {
        if (active == null || !active.id.equals(reply.session())) return;
        if (reply.sequence() == 0 && !reply.accepted() && active.phase == Phase.OPENING) {
            if (active.resident.equals(rejected)) blocked = active.resident;
            else {
                rejected = active.resident;
                nextOpen = System.nanoTime() + OPEN_RETRY_DELAY;
            }
            close(false);
            return;
        }
        if (reply.sequence() < 0) {
            blocked = active.resident;
            close(false);
            return;
        }
        if (reply.sequence() == 0 && active.phase == Phase.OPENING
            || reply.sequence() == active.sequence && active.phase == Phase.WAITING_REPLY) {
            var game = Minecraft.getInstance();
            if (!available(game) || game.level != level || game.gui.screen() != null
                || !ResidentVoiceTarget.available(game.player, active.recipient)) close(true);
            else {
                rejected = null;
                if (SHOW_TIMING && reply.sequence() > 0 && reply.accepted()) {
                    lastResponseMillis = Duration.ofNanos(System.nanoTime() - active.speechEndedAt).toMillis();
                }
                if (reply.sequence() == 0) {
                    active.microphone = new ResidentMicrophone(input);
                    listenAgain();
                } else {
                    if (!reply.accepted()) active.sentences.clear();
                    sendNextSentence();
                }
            }
        }
    }

    private void listenAgain() {
        active.phase = Phase.LISTENING;
        active.deadline = System.nanoTime() + SILENCE;
    }

    private void close(boolean notify) {
        if (active == null) return;
        var finished = active;
        active = null;
        if (finished.microphone != null) finished.microphone.close();
        if (finished.transcript != null) finished.transcript.cancel(true);
        var connection = Minecraft.getInstance().getConnection();
        if (notify && connection != null && NetworkRegistry.hasChannel(connection, ResidentVoicePackets.Conversation.ID.id())) {
            ClientPacketDistributor.sendToServer(new ResidentVoicePackets.Conversation(finished.id, finished.resident, false));
        }
    }

    private void disable(boolean notify) {
        close(notify);
        if (notify && announced) sendAvailability(false);
        announced = false;
        modelStatus = null;
        if (whisper != null) whisper.close();
        whisper = null;
        input = null;
        level = null;
        blocked = null;
        rejected = null;
        status = null;
        lastResponseMillis = -1;
        engineReport = null;
    }

    private void reportEngine(SpeechEvent event) {
        if (!ResidentDiagnosticsConfig.enabled()) {
            engineReport = null;
            return;
        }
        if (engineReport == event) return;
        engineReport = event;
        report(event, NO_SESSION, 0);
    }

    private static void report(SpeechEvent event, UUID session, int phrase) {
        if (!ResidentDiagnosticsConfig.enabled()) return;
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && NetworkRegistry.hasChannel(connection, ResidentVoicePackets.SpeechDiagnostic.ID.id())) {
            ClientPacketDistributor.sendToServer(new ResidentVoicePackets.SpeechDiagnostic(session, phrase, event));
        }
    }

    private void sendAvailability(boolean enabled) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || !NetworkRegistry.hasChannel(connection, ResidentVoicePackets.Availability.ID.id())) return;
        announced = enabled;
        ClientPacketDistributor.sendToServer(new ResidentVoicePackets.Availability(enabled));
    }

    private Component label() {
        if (active != null && active.microphone != null && active.microphone.recording()) {
            if (active.phase == Phase.RECOGNIZING || active.phase == Phase.WAITING_REPLY) {
                return Component.translatable("livingvillages.voice.listening_processing");
            }
            if (SHOW_TIMING && lastResponseMillis >= 0) return Component.translatable("livingvillages.voice.listening_timing",
                Math.round(active.microphone.level()), lastResponseMillis);
            return Component.translatable("livingvillages.voice.listening", Math.round(active.microphone.level()));
        }
        if (active != null && (active.phase == Phase.RECOGNIZING || active.phase == Phase.WAITING_REPLY)) {
            return Component.translatable("livingvillages.voice.processing");
        }
        return status == null ? null : Component.translatable("livingvillages.voice." + status);
    }
}
