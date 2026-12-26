package dev.livingvillages.resident;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.site.Territory;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/// Временно смещает шаг вправо и проводит жителя мимо встречного, сохраняя исходный маршрут.
public final class ResidentPassing {
    private static final Map<Villager, Pass> ACTIVE = new WeakHashMap<>();
    private record Pass(Vec3 corner, Vec3 end, long until, boolean forward) {}

    static void steer(Villager worker, ServerLevel level) {
        var control = worker.getMoveControl();
        if (!worker.onGround() || worker.isSleeping() || worker.onClimbable() || !control.hasWanted()) {
            ACTIVE.remove(worker);
            return;
        }
        var pass = ACTIVE.get(worker);
        if (pass == null) {
            var heading = new Vec3(control.getWantedX() - worker.getX(), 0, control.getWantedZ() - worker.getZ());
            if (heading.lengthSqr() < .01) return;
            pass = encounter(worker, level, heading.normalize());
            if (pass == null) return;
        }
        if (!pass.forward && worker.position().distanceToSqr(pass.corner) < .02)
            pass = new Pass(pass.corner, pass.end, pass.until, true);
        var goal = pass.forward ? pass.end : pass.corner;
        if (level.getGameTime() >= pass.until || worker.position().distanceToSqr(goal) < .02
            || !clear(worker, level, worker.position(), goal)) {
            ACTIVE.remove(worker);
            if (!worker.getNavigation().isDone()) worker.getNavigation().recomputePath();
            return;
        }
        ACTIVE.put(worker, pass);
        control.setWantedPosition(goal.x, goal.y, goal.z, Territory.speed(1));
    }

    private static Pass encounter(Villager worker, ServerLevel level, Vec3 heading) {
        var near = worker.getBoundingBox().inflate(.38, .05, .38);
        for (var other : level.getEntitiesOfClass(Villager.class, near,
            v -> v != worker && v.isAlive() && !v.isSleeping() && Math.abs(v.getY() - worker.getY()) < .45)) {
            var ahead = other.position().subtract(worker.position()).horizontal().normalize();
            if (heading.dot(ahead) < .65) continue;
            var right = new Vec3(-ahead.z, 0, ahead.x);
            var result = plan(worker, level, ahead, right);
            if (result != null) return result;
            // Не сворачиваем в ту же сторону, которую уже выбрал встречный.
            if (ACTIVE.containsKey(other) || Worker.matches(other) && !other.getNavigation().isDone()
                && plan(other, level, ahead.scale(-1), right.scale(-1)) != null) {
                worker.getMoveControl().setWantedPosition(worker.getX(), worker.getY(), worker.getZ(), 0);
                return null;
            }
            return plan(worker, level, ahead, right.scale(-1));
        }
        return null;
    }

    private static Pass plan(Villager worker, ServerLevel level, Vec3 ahead, Vec3 side) {
        var start = worker.position();
        var corner = start.add(side.scale(.82));
        var end = corner.add(ahead.scale(1.1));
        if (!clear(worker, level, start, corner) || !clear(worker, level, corner, end)) return null;
        return new Pass(corner, end, level.getGameTime() + 40, false);
    }

    private static boolean clear(Villager worker, ServerLevel level, Vec3 start, Vec3 end) {
        var swept = worker.getBoundingBox().deflate(.035).move(start.subtract(worker.position()))
            .expandTowards(end.subtract(start));
        if (!level.noCollision(worker, swept)) return false;
        int y = worker.getBlockY();
        for (var feet : BlockPos.betweenClosed(BlockPos.containing(swept.minX, y, swept.minZ),
            BlockPos.containing(swept.maxX, y, swept.maxZ))) {
            if (!safeStep(worker, level, feet)) return false;
        }
        return true;
    }

    /// Проверяет безопасность клетки для обходного шага.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param feet Положение ног жителя в блоках.
    /// @return true для проходимой сухой клетки с опорой.
    public static boolean safeStep(Villager worker, ServerLevel level, BlockPos feet) {
        return Access.stand(level, feet) && level.getFluidState(feet.below()).isEmpty()
            && level.getFluidState(feet.above()).isEmpty()
            && WalkNodeEvaluator.getPathTypeStatic(worker, feet) == PathType.WALKABLE;
    }
}
