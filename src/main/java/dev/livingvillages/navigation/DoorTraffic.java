package dev.livingvillages.navigation;

import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.ResidentPassing;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/// Пропускает встречного жителя у двери. Ожидающий отходит вбок на своей стороне проёма.
public final class DoorTraffic {
    /// Уступает дорогу встречному жителю и записывает ожидание.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @return true, если ожидание прохода занимает текущий такт.
    public static boolean waitForPassage(Villager worker, ServerLevel level, CompoundTag data) {
        if (worker.isSleeping()) return false;
        if (data.contains("yieldTo")) return waiting(worker, level, data);
        if (!data.contains("plot") || data.getIntOr("tier", 0) < 1) return false;
        var origin = PlotLayout.of(data).origin();
        if (origin.distSqr(worker.blockPosition()) > 225) return false;
        var plan = Blueprint.current(data);
        var door = origin.offset(plan.entry());
        if (!door.closerToCenterThan(worker.position(), 2.8) || !level.isLoaded(door)
            || !(level.getBlockState(door).getBlock() instanceof DoorBlock)) return false;
        var inward = plan.front().getOpposite();
        int side = depth(worker, door, inward);
        if (side == 0 && !worker.blockPosition().equals(door)) return false;
        boolean crossing = approaching(worker, door);
        for (var other : level.getEntitiesOfClass(Villager.class, new AABB(door).inflate(2.5, 1, 2.5),
            v -> v != worker && v.isAlive() && !v.isSleeping() && approaching(v, door))) {
            int from = depth(other, door, inward);
            if (side * from > 0) continue;
            if (crossing && Worker.matches(other) && priority(worker, side, other, from)) continue;
            if (side == 0) side = from > 0 ? -1 : 1;
            var away = side > 0 ? inward : inward.getOpposite();
            if (!stepAside(worker, level, door, away, side > 0)) continue;
            data.putInt("yieldTo", other.getId());
            data.putLong("yieldDoor", door.asLong());
            data.putLong("yieldUntil", level.getGameTime() + 60);
            Activity.set(data, "yielding");
            return true;
        }
        return false;
    }

    private static int depth(Villager v, BlockPos door, Direction inward) {
        return (v.getBlockX() - door.getX()) * inward.getStepX()
            + (v.getBlockZ() - door.getZ()) * inward.getStepZ();
    }

    private static boolean priority(Villager a, int side, Villager b, int from) {
        if (side == 0 || from == 0) return side == from ? a.getId() < b.getId() : side == 0;
        return side > 0;
    }

    private static boolean approaching(Villager v, BlockPos door) {
        var data = v.getPersistentData().getCompoundOrEmpty("livingvillages");
        if (data.contains("yieldTo")) return false;
        if (v.blockPosition().equals(door)) return true;
        if (data.getLongOr("enterUntil", 0) > v.level().getGameTime()
            && data.contains("plot") && data.getIntOr("tier", 0) > 0
            && PlotLayout.of(data).origin().offset(Blueprint.current(data).entry()).equals(door)) return true;
        var path = v.getNavigation().getPath();
        if (path == null) return false;
        for (int i = path.getNextNodeIndex(); i < Math.min(path.getNextNodeIndex() + 4, path.getNodeCount()); i++)
            if (path.getNodePos(i).equals(door)) return true;
        return false;
    }

    /// Отводит жителя с внутренней клетки входа.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @return true, если отход начат или уже выполняется.
    public static boolean clearEntrance(Villager worker, ServerLevel level, CompoundTag data) {
        var plan = Blueprint.current(data);
        var door = PlotLayout.of(data).origin().offset(plan.entry());
        var inward = plan.front().getOpposite();
        if (!worker.blockPosition().equals(door.relative(inward))) return false;
        var nav = worker.getNavigation();
        if (!nav.isDone() && data.contains("restSpot")
            && BlockPos.of(data.getLongOr("restSpot", 0)).equals(nav.getTargetPos())) return true;
        if (!stepAside(worker, level, door, inward, true)) return false;
        if (nav.getTargetPos() != null) data.putLong("restSpot", nav.getTargetPos().asLong());
        return true;
    }

    private static boolean stepAside(Villager worker, ServerLevel level, BlockPos door, Direction away, boolean inside) {
        var nav = worker.getNavigation();
        var side = away.getOpposite().getClockWise();
        for (int distance = 1; distance <= 2; distance++) {
            for (int offset : new int[]{1, -1, 2, -2}) {
                var goal = door.relative(away, distance).relative(side, offset);
                if (!inside && !Access.stand(level, goal)) goal = goal.below();
                if (!ResidentPassing.safeStep(worker, level, goal) || !level.noCollision(worker,
                    worker.getBoundingBox().move(Vec3.atBottomCenterOf(goal).subtract(worker.position())))) continue;
                if (inside && level.canSeeSky(goal)) continue;
                if (worker.blockPosition().equals(goal)) {
                    nav.stop();
                    return true;
                }
                var path = nav.createPath(goal, 0);
                if (path == null || !path.canReach() || path.getNodeCount() > 6) continue;
                boolean crosses = false;
                for (int i = 1; i < path.getNodeCount(); i++)
                    if (path.getNodePos(i).atY(door.getY()).equals(door)) crosses = true;
                if (!crosses && nav.moveTo(path, Territory.speed(1))) return true;
            }
        }
        return false;
    }

    private static boolean waiting(Villager worker, ServerLevel level, CompoundTag data) {
        var door = BlockPos.of(data.getLongOr("yieldDoor", 0));
        if (level.getGameTime() < data.getLongOr("yieldUntil", 0)
            && level.getEntity(data.getIntOr("yieldTo", -1)) instanceof Villager other && other.isAlive()
            && door.closerToCenterThan(other.position(), 3.5)
            && (approaching(other, door) || door.closerToCenterThan(other.position(), 1.4))) {
            Activity.set(data, "yielding");
            return true;
        }
        worker.getNavigation().stop();
        data.remove("yieldTo");
        data.remove("yieldDoor");
        data.remove("yieldUntil");
        return false;
    }
}
