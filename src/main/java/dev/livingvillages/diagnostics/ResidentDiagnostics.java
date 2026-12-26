package dev.livingvillages.diagnostics;

import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.voice.ResidentVoiceContext;
import dev.livingvillages.trade.TradeOrders;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/// Собирает серверные события жителей только при включённом журнале текущего мира.
@EventBusSubscriber(modid = "livingvillages")
public final class ResidentDiagnostics {
    /// Уровень важности события в журнале жителей.
    public enum Severity {
        /// Обычное событие.
        INFO,
        /// Предупреждение о затруднении.
        WARNING,
        /// Ошибка выполнения.
        ERROR
    }

    enum Category {
        /// Действия отдельного жителя.
        VILLAGER("The villager"),
        /// События деревни.
        VILLAGE("Village"),
        /// Захват и распознавание речи.
        SPEECH("Speech recognition"),
        /// События голосовой модели.
        MODEL("Voice model"),
        /// Работа самого журнала.
        JOURNAL("Journal");

        private final String tag;
        Category(String tag) { this.tag = tag; }
    }

    private static final int SAMPLE_TICKS = 20;
    private static final int STALL_TICKS = 600;
    private static final int REPEAT_TICKS = 1200;
    private static final int ISSUE_LIMIT = 16;
    private static final long NO_POSITION = Long.MIN_VALUE;
    private static Session session;
    private static WorldDiagnosticLog draining;

    private record Session(MinecraftServer server, WorldDiagnosticLog log, Map<Villager, Observation> residents,
                           LinkedHashMap<VillageWarning, Long> warnings) {}
    private record VillageWarning(String dimension, String village, String event, BlockPos pos) {}
    private record IssueKey(String area, BlockPos target) {}
    private record Issue(String reason, String detail, long reported) {}
    private record ActivityState(String profession, String action, String blocked, long unreachable, long target, String order) {}
    private record Progress(BlockPos pos, int cut, int quarryRow, int quarryCell, int craft,
                            int buildIndex, String projectPhase, int projectCursor, long tradeWork) {}

    private static final class Observation {
        private ActivityState activity;
        private Progress progress;
        private long progressedAt;
        private long reportedStall = Long.MIN_VALUE;
        private final Map<IssueKey, Issue> issues = new LinkedHashMap<>();
    }

    private ResidentDiagnostics() {}

    @SubscribeEvent
    static void tick(ServerTickEvent.Pre event) {
        var server = event.getServer();
        if (draining != null && !draining.alive()) draining = null;
        if (!ResidentDiagnosticsConfig.enabled()) {
            if (session != null && session.server == server) stop(session, "disabled");
        } else if (session == null && draining == null) {
            var world = server.getWorldPath(LevelResource.ROOT).normalize();
            var directory = world.resolve("logs/livingvillages");
            var header = "# Living Villages | save=" + quoted(server.getWorldData().getLevelName())
                + " | folder=" + quoted(world.getFileName() == null ? world.toString() : world.getFileName().toString()) + " | format=2";
            session = new Session(server, new WorldDiagnosticLog(directory, header), new WeakHashMap<>(), new LinkedHashMap<>());
            emit(session, server.overworld(), Severity.INFO, Category.JOURNAL, "enabled", "");
        }
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) {
        if (session != null && session.server == event.getServer()) stop(session, "server_stopping");
        if (draining != null) draining.awaitStop();
    }

    private static void stop(Session current, String reason) {
        emit(current, current.server.overworld(), Severity.INFO, Category.JOURNAL, reason, "");
        current.log.stop();
        draining = current.log;
        session = null;
    }

    /// Проверяет доступность активного журнала для текущего сервера.
    /// @param level Серверное измерение.
    /// @return true, если журнал открыт и доступен для записи.
    public static boolean enabled(ServerLevel level) { return current(level) != null; }

    private static Session current(ServerLevel level) {
        return session != null && session.server == level.getServer() && session.log.alive() ? session : null;
    }

    /// Запоминает изменения рабочего состояния жителя для журнала.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public static void observe(Villager worker, ServerLevel level, CompoundTag data) {
        var current = current(level);
        if (current == null || worker.tickCount % SAMPLE_TICKS != 0) return;
        var seen = current.residents.computeIfAbsent(worker, ignored -> new Observation());
        String order = data.getStringOr("tradeOrder", "");
        var assigned = TradeOrders.assignedWork(worker, level, order);
        var project = assigned == null ? data.getCompoundOrEmpty("tradeProject") : assigned;
        long now = level.getGameTime();
        var nav = worker.getNavigation();
        long target = !nav.isDone() && nav.getTargetPos() != null ? nav.getTargetPos().asLong() : NO_POSITION;
        var state = new ActivityState(profession(worker), Activity.displayAction(data), data.getStringOr("blocked", ""),
            data.getLongOr("unreachable", NO_POSITION), target, assigned == null ? "" : order);
        var progress = new Progress(worker.blockPosition(), data.getIntOr("cut", 0), data.getIntOr("quarryRow", 0),
            data.getIntOr("quarryCell", 0), data.getIntOr("craft", 0), data.getIntOr("building", 0),
            project.getStringOr("phase", ""), project.getIntOr("cursor", 0), data.getLongOr("tradeBreak", 0));
        boolean changed = !state.equals(seen.activity);
        if (changed || !progress.equals(seen.progress)) {
            seen.progressedAt = now;
            seen.reportedStall = Long.MIN_VALUE;
        }
        seen.activity = state;
        seen.progress = progress;
        if (changed) {
            resident(current, level, worker, Severity.INFO, Category.VILLAGER, "activity", describe(state) + vitals(worker, data));
        } else if (now - seen.progressedAt >= STALL_TICKS && working(state, data)
            && (seen.reportedStall == Long.MIN_VALUE || now - seen.reportedStall >= REPEAT_TICKS)) {
            seen.reportedStall = now;
            resident(current, level, worker, Severity.WARNING, Category.VILLAGER, "no_progress", "ticks=" + (now - seen.progressedAt) + " | " + describe(state)
                + vitals(worker, data)
                + " | cut=" + progress.cut + " | quarry=" + progress.quarryRow + "/" + progress.quarryCell
                + " | build=" + progress.buildIndex + " | project_stage=" + progress.projectPhase + "/" + progress.projectCursor);
        }
    }

    /// Регистрирует проблему у рабочего блока и подавляет повторяющиеся записи.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param area Рабочая область или подсистема, для которой выполняется операция.
    /// @param target Цель в блоках мира.
    /// @param reason Код причины проблемы.
    /// @param detail Дополнительные сведения для журнала.
    public static void issue(Villager worker, ServerLevel level, String area, BlockPos target, String reason, String detail) {
        var current = current(level);
        if (current == null) return;
        var seen = current.residents.computeIfAbsent(worker, ignored -> new Observation());
        var key = new IssueKey(area, target.immutable());
        var previous = seen.issues.get(key);
        long now = level.getGameTime();
        if (previous != null && previous.reason.equals(reason)
            && (reason.equals("missing_materials") || Objects.equals(previous.detail, detail))
            && now - previous.reported < REPEAT_TICKS) return;
        if (previous == null && seen.issues.size() >= ISSUE_LIMIT) seen.issues.remove(seen.issues.keySet().iterator().next());
        seen.issues.put(key, new Issue(reason, detail, now));
        resident(current, level, worker, Severity.WARNING, Category.VILLAGER, "blocked", "area=" + area + " | target=" + position(target)
            + " | reason=" + reason + (detail.isEmpty() ? "" : " | " + detail));
    }

    /// Закрывает ранее зарегистрированную проблему, связанную с задачей и позицией.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param area Рабочая область или подсистема, для которой выполняется операция.
    /// @param target Цель в блоках мира.
    public static void resolved(Villager worker, ServerLevel level, String area, BlockPos target) {
        var current = current(level);
        if (current == null) return;
        var seen = current.residents.get(worker);
        if (seen != null && seen.issues.remove(new IssueKey(area, target)) != null) {
            resident(current, level, worker, Severity.INFO, Category.VILLAGER, "unblocked", "area=" + area + " | target=" + position(target));
        }
    }

    /// Записывает ошибку обработки жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param failure Исключение, возникшее при обработке.
    public static void failure(Villager worker, ServerLevel level, Throwable failure) {
        var current = current(level);
        if (current == null) return;
        resident(current, level, worker, Severity.ERROR, Category.VILLAGER, "behavior_exception", exception(failure));
    }

    /// Форматирует исключение для краткой строки журнала.
    /// @param failure Исключение, возникшее при обработке.
    /// @return Строка с типом ошибки и её сообщением.
    public static String exception(Throwable failure) {
        var detail = new StringBuilder(failure.getClass().getName()).append(": ").append(failure.getMessage());
        var frames = failure.getStackTrace();
        for (int index = 0; index < Math.min(5, frames.length); index++) detail.append(" <- ").append(frames[index]);
        return "failure=" + quoted(detail.toString());
    }

    /// Регистрирует вход голосового сеанса и доступный контекст с учётом настроек журнала.
    /// @param worker Житель, выполняющий действие.
    /// @param player Игрок, для которого выполняется операция.
    /// @param id Идентификатор записи.
    /// @param sequence Порядковый номер события или реплики в сеансе.
    /// @param phraseId Идентификатор распознанной фразы.
    /// @param text Распознанный текст.
    /// @param context Контекст голосового взаимодействия.
    public static void voiceInput(Villager worker, ServerPlayer player, UUID id, int sequence, int phraseId, String text, ResidentVoiceContext context) {
        var level = player.level();
        var current = current(level);
        if (current == null) return;
        String phrase = ResidentDiagnosticsConfig.voiceText() ? " | text=" + quoted(text) : "";
        resident(current, level, worker, Severity.INFO, Category.SPEECH, "voice_input", conversation(player, id, phraseId)
            + " | line=" + sequence + " | chars=" + text.length() + " | " + context.journal() + phrase);
    }

    /// Регистрирует результат обработки реплики жителем.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param id Идентификатор записи.
    /// @param sequence Порядковый номер события или реплики в сеансе.
    /// @param intent Идентификатор распознанного намерения.
    /// @param outcome Код результата обработки.
    /// @param severity Важность события.
    /// @param detail Дополнительные сведения для журнала.
    public static void voice(Villager worker, ServerLevel level, UUID id, int sequence, String intent, String outcome,
                      Severity severity, String detail) {
        var current = current(level);
        if (current != null) resident(current, level, worker, severity, Category.MODEL, "voice_result", "session=" + id
            + " | line=" + sequence + " | intent=" + intent + " | result=" + outcome + (detail.isEmpty() ? "" : " | " + detail));
    }

    /// Записывает выполненное рабочее действие у указанного блока.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param kind Тип работы.
    /// @param target Цель в блоках мира.
    public static void workDone(Villager worker, ServerLevel level, String kind, BlockPos target) {
        var current = current(level);
        if (current != null) resident(current, level, worker, Severity.INFO, Category.VILLAGER, "work_done",
            "action=" + kind + " | target=" + position(target));
    }

    private static String quoted(String text) { return new com.google.gson.JsonPrimitive(text).toString(); }

    /// Записывает сведения о еде и запасе сил.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param food Идентификатор съеденного предмета.
    /// @param energy Отображаемый запас сил после приёма пищи.
    public static void meal(Villager worker, ServerLevel level, String food, int energy) {
        var current = current(level);
        if (current != null) resident(current, level, worker, Severity.INFO, Category.VILLAGER, "meal",
            "food=" + food + " | energy_after=" + energy);
    }

    /// Записывает событие исполнения приказа жителю.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param severity Важность события.
    /// @param event Идентификатор события.
    /// @param detail Дополнительные сведения для журнала.
    public static void order(Villager worker, ServerLevel level, Severity severity, String event, String detail) {
        var current = current(level);
        if (current != null) resident(current, level, worker, severity, Category.VILLAGER, event, detail);
    }

    /// Записывает событие в журнал указанной деревни.
    /// @param level Серверное измерение.
    /// @param severity Важность события.
    /// @param event Идентификатор события.
    /// @param id Идентификатор записи.
    /// @param name Отображаемое имя деревни.
    /// @param pos Позиция блока в мире.
    /// @param detail Дополнительные сведения для журнала.
    public static void village(ServerLevel level, Severity severity, String event, String id, String name, BlockPos pos, String detail) {
        var current = current(level);
        if (current == null) return;
        if (severity == Severity.WARNING) {
            var key = new VillageWarning(level.dimension().identifier().toString(), id, event, pos == null ? null : pos.immutable());
            long now = level.getGameTime();
            var previous = current.warnings.get(key);
            if (previous != null && now - previous < REPEAT_TICKS) return;
            if (previous == null && current.warnings.size() >= 256) current.warnings.pollFirstEntry();
            current.warnings.put(key, now);
        }
        emit(current, level, severity, Category.VILLAGE, event, "village=" + id + " | name=" + quoted(name)
            + (pos == null ? "" : " | target=" + position(pos)) + (detail.isEmpty() ? "" : " | " + detail));
    }

    /// Записывает событие голосовой модели в журнал мира.
    /// @param level Серверное измерение.
    /// @param severity Важность события.
    /// @param event Идентификатор события.
    /// @param detail Дополнительные сведения для журнала.
    public static void model(ServerLevel level, Severity severity, String event, String detail) {
        var current = current(level);
        if (current != null) emit(current, level, severity, Category.MODEL, event, detail);
    }

    /// Записывает состояние захвата или распознавания речи в контексте жителя.
    /// @param player Игрок, для которого выполняется операция.
    /// @param resident Житель, участвующий в операции.
    /// @param id Идентификатор записи.
    /// @param phrase Идентификатор голосового фрагмента.
    /// @param severity Важность события.
    /// @param event Идентификатор события.
    /// @param detail Дополнительные сведения для журнала.
    public static void speech(ServerPlayer player, Villager resident, UUID id, int phrase, Severity severity, String event, String detail) {
        var level = resident != null && resident.level() instanceof ServerLevel world ? world : player.level();
        var current = current(level);
        if (current == null) return;
        var context = conversation(player, id, phrase) + (detail.isEmpty() ? "" : " | " + detail);
        if (resident == null) emit(current, level, severity, Category.SPEECH, event, context);
        else resident(current, level, resident, severity, Category.SPEECH, event, context);
    }

    private static String conversation(ServerPlayer player, UUID id, int phrase) {
        return "player=" + player.getStringUUID() + (id == null ? "" : " | session=" + id)
            + (phrase <= 0 ? "" : " | phrase=" + phrase);
    }

    private static String vitals(Villager worker, CompoundTag data) {
        return " | task=" + data.getStringOr("task", "idle") + " | pose=" + worker.getPose()
            + " | health=" + worker.getHealth() + " | energy=" + data.getIntOr("energy", 24000);
    }

    private static boolean working(ActivityState state, CompoundTag data) {
        switch (state.action) {
            case "sleeping", "resting", "relaxing", "listening", "eating", "recovering", "greeting", "waiting_materials" -> { return false; }
        }
        if (!state.order.isEmpty()) return true;
        if (!state.blocked.isEmpty() || state.unreachable != NO_POSITION || state.target != NO_POSITION) return true;
        return switch (state.action) {
            case "idle" -> data.contains("tradeProject") || data.contains("building") || data.contains("grade");
            case "walking", "mining", "chopping", "clearing_leaves", "shearing", "building", "repairing", "dismantling",
                "grading", "going_to_site", "waiting_storage", "waiting_path" -> true;
            default -> false;
        };
    }

    private static String describe(ActivityState state) {
        return "activity=" + state.action + (state.blocked.isEmpty() ? "" : " | project=" + state.blocked)
            + (state.order.isEmpty() ? "" : " | trade_order=" + state.order)
            + (state.unreachable == NO_POSITION ? "" : " | no_path=" + position(BlockPos.of(state.unreachable)))
            + (state.target == NO_POSITION ? "" : " | path_target=" + position(BlockPos.of(state.target)));
    }

    private static void resident(Session current, ServerLevel level, Villager worker, Severity severity, Category category,
                                 String event, String message) {
        String id = worker.getPersistentData().getCompoundOrEmpty("livingvillages").getStringOr("village", "");
        emit(current, level, severity, category, event, "resident=" + worker.getStringUUID() + " | name=" + quoted(worker.getName().getString())
            + " | profession=" + profession(worker) + " | pos=" + position(worker.blockPosition())
            + (id.isEmpty() ? "" : " | village=" + id) + " | " + message);
    }

    private static void emit(Session current, ServerLevel level, Severity severity, Category category, String event, String message) {
        current.log.offer(line(time(level), severity, category, event, "dimension=" + level.dimension().identifier()
            + (message.isEmpty() ? "" : " | " + message)));
    }

    static String line(String time, Severity severity, Category category, String event, String detail) {
        var line = time + " | [" + severity.name() + "] [" + category.tag + "] | event=" + event + " | " + detail;
        int end = Math.min(line.length(), 4096);
        if (end < line.length() && Character.isHighSurrogate(line.charAt(end - 1))) end--;
        return line.substring(0, end).replace('\n', ' ').replace('\r', ' ');
    }

    private static String profession(Villager worker) { return worker.getVillagerData().profession().getRegisteredName(); }

    private static String position(BlockPos pos) { return "(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")"; }

    private static String time(ServerLevel level) {
        long clock = level.getOverworldClockTime();
        int minutes = Math.floorMod(clock + 6000, 24000) * 1440 / 24000;
        return OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            + String.format(Locale.ROOT, " | day=%d %02d:%02d clock=%d tick=%d", Math.floorDiv(clock, 24000) + 1,
                minutes / 60, minutes % 60, clock, level.getGameTime());
    }
}
