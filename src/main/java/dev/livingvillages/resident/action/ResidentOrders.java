package dev.livingvillages.resident.action;

import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.diagnostics.ResidentDiagnostics.Severity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.routine.Resting;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/// Выполняет только явно запущенные команды. На жителя приходится одна текущая команда.
public final class ResidentOrders {
    enum Kind {
        /// Подход к выбранной точке.
        WALK,
        /// Сопровождение цели.
        FOLLOW,
        /// Возвращение домой.
        HOME,
        /// Порученная атака.
        ATTACK,
        /// Защита цели.
        PROTECT,
        /// Сопровождение игрока к месту.
        GUIDE,
        /// Работа с блоками или предметами.
        WORK
    }

    private record Order(Kind kind, UUID target, Vec3 point, ResourceKey<Level> dimension, long until,
            CompoundTag state, ResidentTask work, UUID speaker) {
        void finish(ServerLevel level) {
            if (work != null) work.finish(level.getServer().getLevel(dimension));
        }
    }

    private static final Map<Villager, Order> ACTIVE = new WeakHashMap<>();

    /// Проверяет наличие действующего приказа.
    /// @param worker Житель, выполняющий действие.
    /// @return true, если за жителем закреплено поручение.
    public static boolean active(Villager worker) { return ACTIVE.containsKey(worker); }

    /// Проверяет право игрока заменить текущий приказ.
    /// @param worker Житель, выполняющий действие.
    /// @param player Игрок, для которого выполняется операция.
    /// @return true, если игроку разрешено изменить команду.
    public static boolean mayChange(Villager worker, ServerPlayer player) {
        var order = ACTIVE.get(worker);
        return order == null || player.getUUID().equals(order.speaker);
    }

    /// Запоминает, кто отдал текущую команду.
    /// @param worker Житель, выполняющий действие.
    /// @param player Игрок, для которого выполняется операция.
    public static void assignSpeaker(Villager worker, ServerPlayer player) {
        var order = ACTIVE.get(worker);
        if (order != null) ACTIVE.put(worker, new Order(order.kind, order.target, order.point, order.dimension,
            order.until, order.state, order.work, player.getUUID()));
    }

    static boolean start(Villager worker, ServerLevel level, Kind kind, UUID target, Vec3 point, long ticks) {
        return start(worker, level, kind, target, point, ticks, null);
    }

    static boolean startWork(Villager worker, ServerLevel level, ResidentTask work, long ticks) {
        return start(worker, level, Kind.WORK, null, null, ticks, work);
    }

    private static boolean start(Villager worker, ServerLevel level, Kind kind, UUID target, Vec3 point, long ticks,
            ResidentTask work) {
        if (ticks <= 0) return false;
        long now = level.getGameTime();
        long until = now + Math.min(ticks, Long.MAX_VALUE - now);
        worker.getNavigation().stop();
        Resting.wake(worker, Worker.state(worker, level));
        var old = ACTIVE.put(worker, new Order(kind, target, point, level.dimension(), until, new CompoundTag(), work, null));
        if (old != null) {
            old.finish(level);
            ResidentDiagnostics.order(worker, level, Severity.INFO, "order_ended", "kind=" + old.kind + " | reason=replaced");
        }
        if (ResidentDiagnostics.enabled(level)) ResidentDiagnostics.order(worker, level, Severity.INFO, "order_started",
            "kind=" + kind + " | deadline_tick=" + until + (target == null ? "" : " | target_entity=" + target)
                + (point == null ? "" : " | target_point=" + point));
        return true;
    }

    /// Продолжает приказ или снимает его при завершении и истечении срока.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param home Сохраняемое состояние хозяйства.
    /// @return true, если выполнение приказа занимает текущий такт.
    public static boolean tick(Villager worker, ServerLevel level, CompoundTag home) {
        var order = ACTIVE.get(worker);
        if (order == null) return false;
        boolean sameDimension = order.dimension.equals(level.dimension());
        boolean timedOut = level.getGameTime() >= order.until;
        if (sameDimension && !timedOut && advance(worker, level, home, order)) {
            Worker.prepareMovement(worker, level, home);
            return true;
        }
        end(worker, level, !sameDimension ? "dimension_changed" : timedOut ? "timeout" : "task_stopped",
            sameDimension && timedOut ? Severity.WARNING : Severity.INFO);
        return false;
    }

    static void cancel(Villager worker, ServerLevel level) {
        end(worker, level, "cancelled", Severity.INFO);
    }

    private static void end(Villager worker, ServerLevel level, String reason, Severity severity) {
        var old = ACTIVE.remove(worker);
        if (old == null) return;
        old.finish(level);
        worker.getNavigation().stop();
        ResidentDiagnostics.order(worker, level, severity, "order_ended", "kind=" + old.kind + " | reason=" + reason);
    }

    private static boolean advance(Villager worker, ServerLevel level, CompoundTag home, Order order) {
        var target = order.target != null && level.getEntity(order.target) instanceof LivingEntity entity && entity.isAlive()
            ? entity : null;
        return switch (order.kind) {
            case WALK -> ResidentMovement.walk(worker, level, home, order.state, order.point);
            case FOLLOW -> target != null && ResidentMovement.follow(worker, level, home, order.state, target);
            case HOME -> ResidentMovement.home(worker, level, home);
            case ATTACK -> target != null && allowsCombat(level, order, target) && ResidentCombat.attack(worker, level, home, order.state, target);
            case PROTECT -> target != null && ResidentCombat.protect(worker, level, home, order.state, target,
                enemy -> allowsCombat(level, order, enemy));
            case GUIDE -> target instanceof Player player && ResidentMovement.guide(worker, level, home, order.state, player, order.point);
            case WORK -> order.work.advance(worker, level, home);
        };
    }

    private static boolean allowsCombat(ServerLevel level, Order order, LivingEntity target) {
        if (order.speaker == null || !(target instanceof Player opponent)) return true;
        return level.getEntity(order.speaker) instanceof ServerPlayer speaker && speaker.canHarmPlayer(opponent);
    }
}
