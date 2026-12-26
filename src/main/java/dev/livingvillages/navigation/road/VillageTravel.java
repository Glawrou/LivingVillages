package dev.livingvillages.navigation.road;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/// Соединяет дальний маршрут по дорогам и местную навигацию жителя.
public final class VillageTravel {
    private static final int LOCAL_DISTANCE = 16;

    /// Продолжает дальнюю поездку, сохраняя текущий сектор и задержки перепланирования.
    /// @param worker Житель, которому прокладывается маршрут.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param destination Координаты назначения в блоках.
    /// @param speed Множитель скорости ходьбы.
    /// @return true, если дальняя навигация заняла текущий такт.
    public static boolean advance(Villager worker, ServerLevel level, CompoundTag data, BlockPos destination, double speed) {
        var nav = worker.getNavigation();
        if (destination.distToCenterSqr(worker.position()) <= LOCAL_DISTANCE * LOCAL_DISTANCE && !worker.isInWater()) {
            data.remove("villageTravel");
            return false;
        }
        var villages = Plots.of(level).villages();
        var route = data.getCompoundOrEmpty("villageTravel");
        if (route.getLongOr("goal", Long.MIN_VALUE) != destination.asLong()) {
            route = new CompoundTag();
            route.putLong("goal", destination.asLong());
            route.putLongArray("roads", villages.roadPath(worker.blockPosition(), destination));
            data.put("villageTravel", route);
        }
        var sectors = route.getLongArray("roads").orElseGet(() -> new long[0]);
        long now = level.getGameTime();
        int next = route.getIntOr("next", 0);
        int planned = route.getIntOr("activeStep", -1);
        if (planned >= next && planned < sectors.length) {
            var waypoint = BlockPos.of(sectors[planned]);
            if (waypoint.closerToCenterThan(worker.position(), 2)) {
                next = planned + 1;
                route.remove("activeStep");
            } else if (!nav.isDone() && waypoint.equals(nav.getTargetPos()) && now < route.getLongOr("roadUntil", 0)) {
                return true;
            }
        }
        while (next < sectors.length && BlockPos.of(sectors[next]).closerToCenterThan(worker.position(), 2)) next++;
        route.putInt("next", next);
        if (next < sectors.length && now >= route.getLongOr("roadRetry", 0)) {
            if (now < route.getLongOr("nextSearch", 0)) return true;
            route.putLong("nextSearch", now + 10);
            nav.setRequiredPathLength(40);
            int end = endOfLeg(worker, sectors, next);
            var step = BlockPos.of(sectors[end]);
            var path = level.isLoaded(step) ? nav.createPath(step, 1) : null;
            if (end > next && (!DryRoute.safe(level, path) || !onRoad(path, BlockPos.of(sectors[next - 1]), step))) {
                end = next;
                step = BlockPos.of(sectors[end]);
                path = level.isLoaded(step) ? nav.createPath(step, 1) : null;
            }
            if (DryRoute.safe(level, path) && nav.moveTo(path, Territory.speed(speed))) {
                if (planned != end) {
                    route.putInt("activeStep", end);
                    route.putLong("roadUntil", now + 150);
                }
                if (now < route.getLongOr("roadUntil", 0)) return true;
            }
            nav.stop();
            route.putLong("roadRetry", now + 100);
            route.remove("activeStep");
        }
        if (villages.inside(worker.blockPosition()) && !worker.isInWater()) return false;
        return openTerrain(worker, level, route, destination, speed);
    }

    private static int endOfLeg(Villager worker, long[] sectors, int next) {
        if (next == 0) return next;
        var previous = BlockPos.of(sectors[next - 1]);
        if (!previous.closerToCenterThan(worker.position(), 4)) return next;
        var direction = BlockPos.of(sectors[next]).subtract(previous);
        if (direction.getY() != 0) return next;
        int last = next;
        while (last + 1 < sectors.length && last - next < 3
            && BlockPos.of(sectors[last + 1]).subtract(BlockPos.of(sectors[last])).equals(direction)) last++;
        return last;
    }

    private static boolean onRoad(net.minecraft.world.level.pathfinder.Path path, BlockPos from, BlockPos to) {
        int minX = Math.min(from.getX(), to.getX()) - 2;
        int maxX = Math.max(from.getX(), to.getX()) + 2;
        int minZ = Math.min(from.getZ(), to.getZ()) - 2;
        int maxZ = Math.max(from.getZ(), to.getZ()) + 2;
        for (int index = path.getNextNodeIndex(); index < path.getNodeCount(); index++) {
            var pos = path.getNodePos(index);
            if (pos.getX() < minX || pos.getX() > maxX || pos.getZ() < minZ || pos.getZ() > maxZ) return false;
        }
        return true;
    }

    private static boolean openTerrain(Villager worker, ServerLevel level, CompoundTag route, BlockPos destination, double speed) {
        long now = level.getGameTime();
        var nav = worker.getNavigation();
        if (worker.isInWater()) worker.getJumpControl().jump();
        if (!nav.isDone() && nav.getTargetPos() != null && nav.getTargetPos().asLong() == route.getLongOr("leg", Long.MIN_VALUE)) {
            if (now < route.getLongOr("legUntil", 0)) return true;
            nav.stop();
        }
        if (now < route.getLongOr("openRetry", 0)) return false;
        route.putLong("openRetry", now + 12);
        var offset = Vec3.atBottomCenterOf(destination).subtract(worker.position());
        var center = BlockPos.containing(worker.position().add(offset.normalize().scale(Math.min(24, offset.length()))));
        var goals = new HashSet<BlockPos>();
        for (int z = -3; z <= 3; z += 3) {
            for (int x = -3; x <= 3; x += 3) {
                var column = center.offset(x, 0, z);
                if (!level.isLoaded(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
                var surface = TerrainSurface.above(level, column.getX(), column.getZ());
                if (Access.stand(level, surface)) goals.add(surface);
                else if (level.getFluidState(surface.below()).is(FluidTags.WATER)) goals.add(surface.below());
            }
        }
        if (goals.isEmpty()) return false;
        boolean floating = nav.canFloat();
        nav.setRequiredPathLength(48);
        nav.setCanFloat(true);
        try {
            var path = nav.createPath(goals, 1);
            if (path == null || !path.canReach() || !safeOpenRoute(level, path) || !nav.moveTo(path, Territory.speed(speed))) return false;
            route.putLong("leg", path.getTarget().asLong());
            route.putLong("legUntil", now + 200);
            return true;
        } finally {
            nav.setCanFloat(floating);
        }
    }

    private static boolean safeOpenRoute(ServerLevel level, net.minecraft.world.level.pathfinder.Path path) {
        if (!DryRoute.loaded(level, path)) return false;
        for (int index = path.getNextNodeIndex(); index < path.getNodeCount(); index++) {
            var pos = path.getNodePos(index);
            var fluid = level.getFluidState(pos);
            if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER) || level.getFluidState(pos.below()).is(FluidTags.LAVA)) return false;
        }
        return true;
    }
}
