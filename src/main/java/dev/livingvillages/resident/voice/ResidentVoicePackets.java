package dev.livingvillages.resident.voice;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/// Передаёт серверу идентификаторы и текст реплики, полученный на клиенте.
@EventBusSubscriber(modid = "livingvillages")
public final class ResidentVoicePackets {
    private static final int MAX_TEXT = 320;

    private ResidentVoicePackets() {}

    /// Клиентский сигнал о включённой функции и локальном распознавании.
    /// @param enabled true, если клиент включил голосовое общение.
    public record Availability(boolean enabled) implements CustomPacketPayload {
        /// Идентификатор сообщения о доступности клиента.
        public static final Type<Availability> ID = new Type<>(Identifier.parse("livingvillages:voice_availability"));

        /// @return тип сообщения о доступности клиента
        @Override
        public Type<Availability> type() { return ID; }
    }

    /// Состояния готовности голосовой функции на сервере.
    public enum Readiness {
        /// Функция запрещена.
        DISABLED,
        /// Загружается модель.
        WARMING,
        /// Сервер принимает разговоры.
        READY,
        /// Модель недоступна.
        FAILED
    }

    /// Снимок готовности модели для клиента, включившего голосовую функцию.
    /// @param readiness Состояние готовности серверной модели.
    public record ModelStatus(Readiness readiness) implements CustomPacketPayload {
        /// Идентификатор состояния серверной модели.
        public static final Type<ModelStatus> ID = new Type<>(Identifier.parse("livingvillages:voice_model_status"));

        /// @return тип состояния серверной модели
        @Override
        public Type<ModelStatus> type() { return ID; }
    }

    /// Уровни громкости распознанной речи для диагностики.
    public enum Volume {
        /// Шёпот.
        WHISPER,
        /// Обычная речь.
        NORMAL,
        /// Крик.
        SHOUT;

        /// @return квадрат максимальной дистанции слышимости в блоках
        public int rangeSquared() { return ResidentVoiceTarget.LISTEN_DISTANCE_SQUARED; }
    }

    /// Открытие или закрытие сессии с выбранным жителем.
    /// @param session Идентификатор голосового сеанса.
    /// @param resident Идентификатор выбранного жителя.
    /// @param open true для открытия сеанса, false для закрытия.
    public record Conversation(UUID session, UUID resident, boolean open) implements CustomPacketPayload {
        /// Идентификатор сообщения о сессии.
        public static final Type<Conversation> ID = new Type<>(Identifier.parse("livingvillages:voice_session"));

        /// @return тип сообщения о сессии
        @Override
        public Type<Conversation> type() { return ID; }
    }

    /// Текст запроса, порядковый номер реплики и заявленная громкость.
    /// @param session Идентификатор голосового сеанса.
    /// @param resident Идентификатор жителя, которому адресована реплика.
    /// @param sequence Порядковый номер реплики внутри сеанса.
    /// @param phrase Номер аудиофразы внутри сеанса.
    /// @param volume Индекс категории громкости из Volume.
    /// @param text Распознанный текст фразы.
    public record Line(UUID session, UUID resident, int sequence, int phrase, int volume, String text) implements CustomPacketPayload {
        private static final Type<Line> ID = new Type<>(Identifier.parse("livingvillages:voice_line"));

        /// @return тип сообщения с репликой
        @Override
        public Type<Line> type() { return ID; }
    }

    /// Продлевает разговор, пока клиент обнаруживает слышимую речь.
    /// @param session Идентификатор голосового сеанса.
    /// @param volume Индекс категории громкости из Volume.
    public record Speech(UUID session, int volume) implements CustomPacketPayload {
        /// Идентификатор отметки о речи.
        public static final Type<Speech> ID = new Type<>(Identifier.parse("livingvillages:voice_speech"));

        /// @return тип отметки о речи
        @Override
        public Type<Speech> type() { return ID; }
    }

    /// Фиксирует серверный контекст в момент отправки аудиофразы на распознавание.
    /// @param session Идентификатор голосового сеанса.
    /// @param phrase Номер аудиофразы внутри сеанса.
    /// @param volume Индекс категории громкости из Volume.
    public record PhraseEnd(UUID session, int phrase, int volume) implements CustomPacketPayload {
        /// Идентификатор отметки об окончании фразы.
        public static final Type<PhraseEnd> ID = new Type<>(Identifier.parse("livingvillages:voice_phrase_end"));

        /// @return тип отметки об окончании фразы
        @Override
        public Type<PhraseEnd> type() { return ID; }
    }

    /// Ограниченный набор диагностических состояний клиента без текста или аудио.
    public enum SpeechEvent {
        /// Клиентское распознавание готово.
        READY,
        /// Не указаны исполняемый файл или модель Whisper.
        NOT_CONFIGURED,
        /// Локальная модель не запустилась или остановилась.
        ENGINE_FAILED,
        /// Клиент не смог открыть или читать микрофон.
        MICROPHONE_FAILED,
        /// Распознавание не вернуло ни одного предложения.
        EMPTY_TRANSCRIPT,
        /// Вызов локальной модели завершился ошибкой.
        RECOGNITION_FAILED,
        /// Истекло время ожидания результата распознавания.
        RECOGNITION_TIMEOUT,
        /// Клиент отбросил реплику из-за очереди или задержки захвата.
        CAPTURE_DROPPED
    }

    /// Диагностика локального распознавания. Нулевая фраза означает событие без номера реплики.
    /// @param session Идентификатор голосового сеанса.
    /// @param phrase Номер аудиофразы внутри сеанса.
    /// @param event Код события локального распознавания.
    public record SpeechDiagnostic(UUID session, int phrase, SpeechEvent event) implements CustomPacketPayload {
        /// Идентификатор необязательного диагностического канала.
        public static final Type<SpeechDiagnostic> ID = new Type<>(Identifier.parse("livingvillages:speech_diagnostic"));

        /// @return тип сообщения о состоянии распознавания
        @Override
        public Type<SpeechDiagnostic> type() { return ID; }
    }

    /// Подтверждает начало сессии или завершение реплики. Номер ноль означает начало.
    /// @param session Идентификатор голосового сеанса.
    /// @param sequence Порядковый номер реплики внутри сеанса.
    /// @param accepted true, если открытие сеанса или реплика приняты.
    /// @param gestureTicks Длительность жеста в игровых тактах или 0.
    public record Reply(UUID session, int sequence, boolean accepted, int gestureTicks) implements CustomPacketPayload {
        /// Идентификатор подтверждения.
        public static final Type<Reply> ID = new Type<>(Identifier.parse("livingvillages:voice_reply"));

        /// @return тип подтверждения
        @Override
        public Type<Reply> type() { return ID; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2").optional();
        registrar.playToServer(Availability.ID, ByteBufCodecs.BOOL.map(Availability::new, Availability::enabled),
            (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ResidentVoiceConversations.availability(player, packet.enabled());
            });
        registrar.playToClient(ModelStatus.ID, ByteBufCodecs.idMapper(index -> Readiness.values()[index], Readiness::ordinal)
            .map(ModelStatus::new, ModelStatus::readiness));
        registrar.playToServer(Conversation.ID, StreamCodec.composite(UUIDUtil.STREAM_CODEC, Conversation::session,
            UUIDUtil.STREAM_CODEC, Conversation::resident, ByteBufCodecs.BOOL, Conversation::open, Conversation::new),
            (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ResidentVoiceConversations.change(player, packet);
            });
        registrar.playToServer(Line.ID, StreamCodec.composite(UUIDUtil.STREAM_CODEC, Line::session,
            UUIDUtil.STREAM_CODEC, Line::resident, ByteBufCodecs.VAR_INT, Line::sequence,
            ByteBufCodecs.VAR_INT, Line::phrase, ByteBufCodecs.VAR_INT, Line::volume,
            ByteBufCodecs.stringUtf8(MAX_TEXT), Line::text, Line::new),
            (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ResidentVoiceConversations.receive(player, packet);
            });
        registrar.playToServer(PhraseEnd.ID, StreamCodec.composite(UUIDUtil.STREAM_CODEC, PhraseEnd::session,
            ByteBufCodecs.VAR_INT, PhraseEnd::phrase, ByteBufCodecs.VAR_INT, PhraseEnd::volume, PhraseEnd::new),
            (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ResidentVoiceConversations.phraseEnd(player, packet);
            });
        registrar.playToServer(SpeechDiagnostic.ID, StreamCodec.composite(UUIDUtil.STREAM_CODEC, SpeechDiagnostic::session,
            ByteBufCodecs.VAR_INT, SpeechDiagnostic::phrase,
            ByteBufCodecs.idMapper(index -> SpeechEvent.values()[index], SpeechEvent::ordinal), SpeechDiagnostic::event,
            SpeechDiagnostic::new), (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ResidentVoiceConversations.diagnose(player, packet);
            });
        registrar.playToServer(Speech.ID, StreamCodec.composite(UUIDUtil.STREAM_CODEC, Speech::session,
            ByteBufCodecs.VAR_INT, Speech::volume, Speech::new), (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ResidentVoiceConversations.speech(player, packet);
            });
        registrar.playToClient(Reply.ID, StreamCodec.composite(UUIDUtil.STREAM_CODEC, Reply::session,
            ByteBufCodecs.VAR_INT, Reply::sequence, ByteBufCodecs.BOOL, Reply::accepted,
            ByteBufCodecs.VAR_INT, Reply::gestureTicks, Reply::new));
    }
}
