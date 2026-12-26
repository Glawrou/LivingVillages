package dev.livingvillages.resident.safety;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Node;

/// Хранит замеченных криперов отдельно от боевых целей лучника и исключает опасные шаги из маршрутов.
public final class CreeperAvoidance {
    private static final Map<Villager, CreeperAvoidance> WATCH = new WeakHashMap<>();
    private static final int BUFFER = 10;
    private static final int CLEAR = 12;
    private final List<BlockPos> hazards = new ArrayList<>();
    private long nextScan;
    private boolean leaving;

    private CreeperAvoidance() {}

    /// Удаляет временную область обхода угрозы для жителя.
    /// @param worker Житель, выполняющий действие.
    public static void clear(Villager worker) {
        WATCH.remove(worker);
    }

    /// Обновляет положение угрозы и ограничения движения жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param armed true, если обнаружено непосредственное приближение взрыва.
    /// @return Позиция обнаруженной угрозы или null.
    public static BlockPos update(Villager worker, ServerLevel level, boolean armed) {
        if (armed) {
            clear(worker);
            return null;
        }
        var watch = WATCH.computeIfAbsent(worker, ignored -> new CreeperAvoidance());
        if (level.getGameTime() >= watch.nextScan) watch.scan(worker, level);
        return watch.closest(worker.blockPosition());
    }

    private void scan(Villager worker, ServerLevel level) {
        nextScan = level.getGameTime() + 4;
        hazards.clear();
        for (var mob : level.getEntitiesOfClass(Creeper.class, worker.getBoundingBox().inflate(16),
            e -> e.isAlive() && worker.hasLineOfSight(e))) hazards.add(mob.blockPosition());
        var nav = worker.getNavigation();
        var path = nav.getPath();
        if (hazards.isEmpty() || path == null) return;
        var origin = worker.blockPosition();
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            if (!safe(origin, path.getNodePos(i))) {
                nav.stop();
                break;
            }
        }
    }

    private BlockPos closest(BlockPos origin) {
        BlockPos nearest = null;
        double limit = leaving ? CLEAR * CLEAR : BUFFER * BUFFER;
        for (var pos : hazards) {
            double distance = origin.distSqr(pos);
            if (distance < limit) {
                nearest = pos;
                limit = distance;
            }
        }
        leaving = nearest != null;
        return nearest;
    }

    /// Проверяет допустимость шага при активном обходе угрозы.
    /// @param worker Житель, выполняющий действие.
    /// @param from Начальная точка в блоках мира.
    /// @param to Конечная точка в блоках мира.
    /// @return true, если шаг соответствует ограничениям маршрута.
    public static boolean allows(Villager worker, BlockPos from, BlockPos to) {
        var watch = WATCH.get(worker);
        return watch == null || watch.safe(from, to);
    }

    private boolean safe(BlockPos from, BlockPos to) {
        for (var pos : hazards) {
            if (to.distSqr(pos) < Math.min(BUFFER * BUFFER, from.distSqr(pos))) return false;
        }
        return true;
    }

    /// Убирает из списка соседей шаги в опасную зону, оставляя возможность выйти из неё.
    /// @param worker житель, для которого строится путь
    /// @param from текущая точка поиска
    /// @param neighbors массив соседних узлов, изменяемый на месте
    /// @param count исходное число узлов
    /// @return количество допустимых узлов в начале массива
    public static int filter(Villager worker, BlockPos from, Node[] neighbors, int count) {
        var watch = WATCH.get(worker);
        if (watch == null || watch.hazards.isEmpty()) return count;
        int kept = 0;
        for (int i = 0; i < count; i++) {
            if (watch.safe(from, neighbors[i].asBlockPos())) neighbors[kept++] = neighbors[i];
        }
        return kept;
    }
}
