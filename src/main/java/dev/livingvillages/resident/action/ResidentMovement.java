package dev.livingvillages.resident.action;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.navigation.road.VillageTravel;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/// Использует штатную навигацию и вход в дом для явно запрошенного движения.
public final class ResidentMovement {
    static boolean walk(Villager worker, ServerLevel level, CompoundTag home, CompoundTag route, Vec3 point) {
        var goal = BlockPos.containing(point);
        if (level.isOutsideBuildHeight(goal) || !level.getWorldBorder().isWithinBounds(goal)) return false;
        Activity.set(home, "walking");
        if (worker.blockPosition().equals(goal)) {
            double dx = point.x - worker.getX();
            double dz = point.z - worker.getZ();
            if (dx * dx + dz * dz <= .09) return false;
            worker.getNavigation().stop();
            worker.getMoveControl().setWantedPosition(point.x, worker.getY(), point.z, Territory.speed(1));
            return true;
        }
        move(worker, level, route, goal, 0);
        return true;
    }

    /// Продолжает движение жителя за выбранной целью, сохраняя состояние маршрута.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param home Сохраняемое состояние хозяйства.
    /// @param route Состояние маршрута сопровождения.
    /// @param target Существо, за которым следует житель.
    /// @return true, если сопровождение продолжается.
    public static boolean follow(Villager worker, ServerLevel level, CompoundTag home, CompoundTag route, LivingEntity target) {
        worker.getLookControl().setLookAt(target);
        if (worker.distanceToSqr(target) <= 6.25) {
            worker.getNavigation().stop();
            return true;
        }
        Activity.set(home, "walking");
        move(worker, level, route, target.blockPosition(), 1);
        return true;
    }

    static boolean guide(Villager worker, ServerLevel level, CompoundTag home, CompoundTag route, Player player, Vec3 point) {
        var goal = BlockPos.containing(point);
        boolean arrived = worker.blockPosition().equals(goal);
        double gap = worker.distanceToSqr(player);
        if (arrived && gap <= 4) return false;
        boolean waiting = arrived || gap >= 25 || route.getBooleanOr("waitingPlayer", false) && gap > 4;
        route.putBoolean("waitingPlayer", waiting);
        if (waiting) {
            Activity.set(home, "waiting_player");
            worker.getNavigation().stop();
            worker.getLookControl().setLookAt(player);
        } else {
            Activity.set(home, "guiding_player");
            if (worker.distanceToSqr(point) <= 48 * 48) move(worker, level, route, goal, 0);
            else guideLeg(worker, level, route, point);
        }
        return true;
    }

    private static void guideLeg(Villager worker, ServerLevel level, CompoundTag route, Vec3 point) {
        long now = level.getGameTime();
        var nav = worker.getNavigation();
        if (now < route.getLongOr("walkRetry", 0) || !nav.isDone() && DryRoute.safe(level, nav.getPath())) return;
        route.putLong("walkRetry", now + 10);
        var center = BlockPos.containing(worker.position().add(point.subtract(worker.position()).normalize().scale(24)));
        var goals = new HashSet<BlockPos>();
        for (var pos : BlockPos.betweenClosed(center.offset(-2, -3, -2), center.offset(2, 3, 2))) {
            if (level.isLoaded(pos) && Access.stand(level, pos)) goals.add(pos.immutable());
        }
        if (goals.isEmpty()) return;
        nav.setRequiredPathLength(48);
        var path = nav.createPath(goals, 0);
        if (DryRoute.safe(level, path)) nav.moveTo(path, Territory.speed(1));
    }

    static boolean home(Villager worker, ServerLevel level, CompoundTag home) {
        if (home.getIntOr("tier", 0) < 1 || !home.contains("plot") || home.contains("packed")) return false;
        var origin = PlotLayout.of(home).origin();
        var plan = Blueprint.current(home);
        var door = origin.offset(plan.entry());
        var inside = door.relative(plan.front().getOpposite());
        boolean atEntrance = worker.blockPosition().equals(inside)
            && !Territory.doorway(door).intersects(worker.getBoundingBox());
        if (atEntrance || HomeEntry.arrived(worker, level, home)) return false;
        Activity.set(home, "going_home");
        HomeEntry.enter(worker, home, origin, 1.5);
        return true;
    }

    private static void move(Villager worker, ServerLevel level, CompoundTag route, BlockPos goal, int accuracy) {
        if (VillageTravel.advance(worker, level, route, goal, 1)) return;
        long now = level.getGameTime();
        if (now < route.getLongOr("walkRetry", 0) || !level.isLoaded(goal)) return;
        var nav = worker.getNavigation();
        if (!nav.isDone() && route.getLongOr("walkGoal", Long.MIN_VALUE) == goal.asLong()
            && DryRoute.safe(level, nav.getPath())) {
            route.putLong("walkRetry", now + 10);
            return;
        }
        nav.setRequiredPathLength((float)Math.clamp(Math.sqrt(goal.distToCenterSqr(worker.position())) + 16, 48, 96));
        var path = nav.createPath(goal, accuracy);
        if (DryRoute.safe(level, path)) {
            nav.moveTo(path, Territory.speed(1));
            route.putLong("walkGoal", goal.asLong());
        } else nav.stop();
        route.putLong("walkRetry", now + 10);
    }
}
