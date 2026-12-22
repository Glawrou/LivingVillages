package dev.livingvillages;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Собирает серверные события жителей только при включённом журнале текущего мира. */
@EventBusSubscriber(modid = "livingvillages")
final class ResidentDiagnostics {
    private static final int SAMPLE_TICKS = 20;
    private static final int STALL_TICKS = 600;
    private static final int REPEAT_TICKS = 1200;
    private static final int ISSUE_LIMIT = 16;
    private static final long NO_POSITION = Long.MIN_VALUE;
    private static Session session;
    private static WorldDiagnosticLog draining;

    private record Session(MinecraftServer server, WorldDiagnosticLog log, Map<Villager, Observation> residents) {}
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
                + " | folder=" + quoted(world.getFileName() == null ? world.toString() : world.getFileName().toString());
            session = new Session(server, new WorldDiagnosticLog(directory, header), new WeakHashMap<>());
            session.log.offer(time(server.overworld()) + " | journal | enabled");
        }
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) {
        if (session != null && session.server == event.getServer()) stop(session, "server_stopping");
        if (draining != null) draining.awaitStop();
    }

    private static void stop(Session current, String reason) {
        current.log.offer(time(current.server.overworld()) + " | journal | " + reason);
        current.log.stop();
        draining = current.log;
        session = null;
    }

    static boolean enabled(ServerLevel level) { return current(level) != null; }

    private static Session current(ServerLevel level) {
        return session != null && session.server == level.getServer() && session.log.alive() ? session : null;
    }

    static void observe(Villager worker, ServerLevel level, CompoundTag data) {
        var current = current(level);
        if (current == null || worker.tickCount % SAMPLE_TICKS != 0) return;
        var seen = current.residents.computeIfAbsent(worker, ignored -> new Observation());
        String order = data.getStringOr("tradeOrder", "");
        var assigned = TradeOrders.assignedWork(worker, level, order);
        var project = assigned == null ? data.getCompoundOrEmpty("tradeProject") : assigned;
        long now = level.getGameTime();
        var nav = worker.getNavigation();
        long target = !nav.isDone() && nav.getTargetPos() != null ? nav.getTargetPos().asLong() : NO_POSITION;
        var state = new ActivityState(profession(worker), Activity.action(data), data.getStringOr("blocked", ""),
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
            emit(current, level, worker, "activity", describe(state) + " | energy=" + data.getIntOr("energy", 24000));
        } else if (now - seen.progressedAt >= STALL_TICKS && working(state, data)
            && (seen.reportedStall == Long.MIN_VALUE || now - seen.reportedStall >= REPEAT_TICKS)) {
            seen.reportedStall = now;
            emit(current, level, worker, "no_progress", "ticks=" + (now - seen.progressedAt) + " | " + describe(state)
                + " | cut=" + progress.cut + " | quarry=" + progress.quarryRow + "/" + progress.quarryCell
                + " | build=" + progress.buildIndex + " | project_stage=" + progress.projectPhase + "/" + progress.projectCursor);
        }
    }

    static void issue(Villager worker, ServerLevel level, String area, BlockPos target, String reason, String detail) {
        var current = current(level);
        if (current == null) return;
        var seen = current.residents.computeIfAbsent(worker, ignored -> new Observation());
        var key = new IssueKey(area, target.immutable());
        var previous = seen.issues.get(key);
        long now = level.getGameTime();
        if (previous != null && previous.reason.equals(reason) && Objects.equals(previous.detail, detail)
            && now - previous.reported < REPEAT_TICKS) return;
        if (previous == null && seen.issues.size() >= ISSUE_LIMIT) seen.issues.remove(seen.issues.keySet().iterator().next());
        seen.issues.put(key, new Issue(reason, detail, now));
        emit(current, level, worker, "blocked", "area=" + area + " | target=" + position(target)
            + " | reason=" + reason + (detail.isEmpty() ? "" : " | " + detail));
    }

    static void resolved(Villager worker, ServerLevel level, String area, BlockPos target) {
        var current = current(level);
        if (current == null) return;
        var seen = current.residents.get(worker);
        if (seen != null && seen.issues.remove(new IssueKey(area, target)) != null) {
            emit(current, level, worker, "unblocked", "area=" + area + " | target=" + position(target));
        }
    }

    static void failure(Villager worker, ServerLevel level, Throwable failure) {
        var current = current(level);
        if (current == null) return;
        var detail = new StringBuilder(failure.getClass().getName()).append(": ").append(failure.getMessage());
        var frames = failure.getStackTrace();
        for (int index = 0; index < Math.min(5, frames.length); index++) detail.append(" <- ").append(frames[index]);
        emit(current, level, worker, "error", detail.toString());
    }

    static void voiceInput(Villager worker, ServerLevel level, java.util.UUID id, int sequence, String text, ResidentVoiceContext context) {
        var current = current(level);
        if (current == null) return;
        String phrase = ResidentDiagnosticsConfig.voiceText() ? " | text=" + quoted(text) : "";
        emit(current, level, worker, "voice_input", "session=" + id + " | line=" + sequence + " | " + context.journal() + phrase);
    }

    static void voice(Villager worker, ServerLevel level, java.util.UUID id, int sequence, String intent, String outcome) {
        var current = current(level);
        if (current != null) emit(current, level, worker, "voice_result", "session=" + id + " | line=" + sequence
            + " | intent=" + intent + " | result=" + outcome);
    }

    static void workDone(Villager worker, ServerLevel level, String kind, BlockPos target) {
        var current = current(level);
        if (current != null) emit(current, level, worker, "work_done", "action=" + kind + " | target=" + position(target));
    }

    private static String quoted(String text) { return new com.google.gson.JsonPrimitive(text).toString(); }

    static void meal(Villager worker, ServerLevel level, String food, int energy) {
        var current = current(level);
        if (current != null) emit(current, level, worker, "meal", "food=" + food + " | energy_after=" + energy);
    }

    private static boolean working(ActivityState state, CompoundTag data) {
        switch (state.action) {
            case "sleeping", "resting", "relaxing", "listening", "eating", "recovering", "greeting" -> { return false; }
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

    private static void emit(Session current, ServerLevel level, Villager worker, String type, String message) {
        var line = time(level) + " | " + type + " | " + worker.getName().getString() + " | " + worker.getStringUUID()
            + " | " + profession(worker) + " | " + level.dimension().identifier() + " " + position(worker.blockPosition())
            + " | " + message;
        current.log.offer(line.substring(0, Math.min(line.length(), 2048)).replace('\n', ' ').replace('\r', ' '));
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
