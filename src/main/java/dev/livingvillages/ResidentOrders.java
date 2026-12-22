package dev.livingvillages;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Выполняет только явно запущенные команды. На жителя приходится одна текущая команда. */
final class ResidentOrders {
    enum Kind { WALK, FOLLOW, HOME, ATTACK, PROTECT, GUIDE, WORK }

    private record Order(Kind kind, UUID target, Vec3 point, ResourceKey<Level> dimension, long until,
            CompoundTag state, ResidentTask work) {
        void finish(ServerLevel level) {
            if (work != null) work.finish(level.getServer().getLevel(dimension));
        }
    }

    private static final Map<Villager, Order> ACTIVE = new WeakHashMap<>();

    static boolean active(Villager worker) { return ACTIVE.containsKey(worker); }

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
        var old = ACTIVE.put(worker, new Order(kind, target, point, level.dimension(), until, new CompoundTag(), work));
        if (old != null) old.finish(level);
        return true;
    }

    static boolean tick(Villager worker, ServerLevel level, CompoundTag home) {
        var order = ACTIVE.get(worker);
        if (order == null) return false;
        if (order.dimension.equals(level.dimension()) && level.getGameTime() < order.until
            && advance(worker, level, home, order)) {
            Worker.prepareMovement(worker, level, home);
            return true;
        }
        cancel(worker, level);
        return false;
    }

    static void cancel(Villager worker, ServerLevel level) {
        var old = ACTIVE.remove(worker);
        if (old == null) return;
        old.finish(level);
        worker.getNavigation().stop();
    }

    private static boolean advance(Villager worker, ServerLevel level, CompoundTag home, Order order) {
        var target = order.target != null && level.getEntity(order.target) instanceof LivingEntity entity && entity.isAlive()
            ? entity : null;
        return switch (order.kind) {
            case WALK -> ResidentMovement.walk(worker, level, home, order.state, order.point);
            case FOLLOW -> target != null && ResidentMovement.follow(worker, level, home, order.state, target);
            case HOME -> ResidentMovement.home(worker, level, home);
            case ATTACK -> target != null && ResidentCombat.attack(worker, level, home, order.state, target);
            case PROTECT -> target != null && ResidentCombat.protect(worker, level, home, order.state, target);
            case GUIDE -> target instanceof Player player && ResidentMovement.guide(worker, level, home, order.state, player, order.point);
            case WORK -> order.work.advance(worker, level, home);
        };
    }
}
