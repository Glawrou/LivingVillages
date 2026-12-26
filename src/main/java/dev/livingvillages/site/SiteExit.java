package dev.livingvillages.site;

import dev.livingvillages.construction.ConstructionSite;
import dev.livingvillages.navigation.DoorLane;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.ResidentPassing;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/// Ищет выход с любого этажа к свободной клетке за периметром дома.
public final class SiteExit {
    private static final Map<Villager, SiteExit> EXITS = new WeakHashMap<>();
    private final BlockPos origin;
    private final CompoundTag doorState = new CompoundTag();
    private Vec3 lastPosition;
    private int lastProgress;
    private int retry;

    private SiteExit(BlockPos origin, Villager worker) {
        this.origin = origin;
        lastPosition = worker.position();
        lastProgress = worker.tickCount;
        worker.getNavigation().stop();
    }

    /// Начинает вывод жителя с закрытой стройки и сохраняет состояние выхода.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param origin Начало участка в блоках мира.
    public static void walk(Villager worker, ServerLevel level, BlockPos origin) {
        var exit = EXITS.get(worker);
        if (exit == null || !exit.origin.equals(origin)) {
            exit = new SiteExit(origin, worker);
            EXITS.put(worker, exit);
        }
        exit.advance(worker, level);
    }

    /// Проверяет двери по пути выхода со стройки.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    public static void doors(Villager worker, ServerLevel level, CompoundTag data) {
        var exit = EXITS.get(worker);
        if (exit == null) return;
        var state = data == null ? exit.doorState : data;
        Territory.doors(worker, level, state);
        Territory.climb(worker);
        if (data == null) DoorLane.steer(worker, level, state);
    }

    /// Сопровождает ранее начатый выход и снимает состояние, когда выход закончен.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @return true, пока житель продолжает выход.
    public static boolean finish(Villager worker, ServerLevel level, CompoundTag data) {
        var exit = EXITS.get(worker);
        if (exit == null) return false;
        if (ConstructionSite.closed(worker, level, exit.origin)
            && !worker.getNavigation().isDone() && worker.tickCount - exit.lastProgress < 120) {
            doors(worker, level, data);
            if (data != null) Activity.set(data, "moving");
            return true;
        }
        EXITS.remove(worker);
        return false;
    }

    private void advance(Villager worker, ServerLevel level) {
        if (worker.position().distanceToSqr(lastPosition) > 1) {
            lastPosition = worker.position();
            lastProgress = worker.tickCount;
        }
        if (worker.tickCount < retry) return;
        retry = worker.tickCount + 20;
        var nav = worker.getNavigation();
        boolean stuck = worker.tickCount - lastProgress >= 120;
        if (!nav.isDone() && !stuck) return;
        var options = new HashSet<BlockPos>();
        int gap = 2;
        for (int i = 0; i < PlotLayout.SIZE; i++) {
            for (int edge : new int[]{-gap, PlotLayout.SIZE - 1 + gap}) {
                add(worker, level, options, origin.offset(edge, 0, i));
                add(worker, level, options, origin.offset(i, 0, edge));
            }
        }
        if (options.isEmpty()) return;
        if (stuck) {
            // После разборки пола или лестницы обычного выхода может уже не быть.
            var closest = options.stream().min(Comparator.comparingDouble(p -> p.distSqr(worker.blockPosition()))).orElseThrow();
            nav.stop();
            worker.teleportTo(closest.getX() + .5, closest.getY(), closest.getZ() + .5);
            EXITS.remove(worker);
            return;
        }
        var path = nav.createPath(options, 0);
        if (path != null && path.canReach()) nav.moveTo(path, Territory.speed(1));
    }

    private void add(Villager worker, ServerLevel level, HashSet<BlockPos> options, BlockPos column) {
        if (!Territory.around(origin).contains(column)) return;
        for (int dy = 0; dy <= 2; dy++) {
            var feet = column.above(dy);
            if (ResidentPassing.safeStep(worker, level, feet) && !ConstructionSite.closed(worker, level, feet)
                && level.noCollision(worker, new AABB(feet).expandTowards(0, 1, 0))
                && level.getEntitiesOfClass(Villager.class, new AABB(feet)).isEmpty()) {
                options.add(feet);
                return;
            }
        }
    }
}
