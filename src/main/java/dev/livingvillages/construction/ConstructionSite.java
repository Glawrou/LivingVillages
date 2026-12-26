package dev.livingvillages.construction;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.navigation.WalkingMap;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.site.SiteExit;
import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Node;

/// Ограничивает вход в строящийся дом и выводит жильцов и гостей за его границы.
public final class ConstructionSite {
    private final BlockPos origin;
    private final WeakReference<Villager> builder;

    /// Создаёт ограничение доступа к площадке, пока её строитель остаётся активен.
    /// @param origin Начало области в блоках мира.
    /// @param worker Житель, выполняющий действие.
    public ConstructionSite(BlockPos origin, Villager worker) {
        this.origin = origin;
        builder = new WeakReference<>(worker);
    }

    /// Проверяет, является ли житель строителем этого объекта.
    /// @param worker Житель, выполняющий действие.
    /// @return true, если житель совпадает с владельцем стройки.
    public boolean owns(Villager worker) { return builder.get() == worker; }

    /// Проверяет, продолжает ли строитель работать в мире.
    /// @return true, если строитель жив и остаётся работником.
    public boolean active() {
        var worker = builder.get();
        return worker != null && worker.isAlive() && LivingVillages.isWorker(worker);
    }

    /// Проверяет, запрещён ли данному жителю вход в клетку стройки.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true, если клетка относится к активной чужой стройке.
    public static boolean closed(Villager worker, ServerLevel level, BlockPos pos) {
        var map = WalkingMap.existing(level);
        var site = map == null ? null : map.siteAt(pos);
        return site != null && !site.owns(worker);
    }

    /// Удаляет из массива шаги на чужую стройку, оставляя путь из дома открытым.
    /// @param worker житель, для которого ищется путь
    /// @param level серверное измерение
    /// @param from текущая точка поиска
    /// @param nodes массив соседних узлов
    /// @param count число заполненных узлов
    /// @return число оставшихся узлов в начале массива
    public static int filter(Villager worker, ServerLevel level, BlockPos from, Node[] nodes, int count) {
        var map = WalkingMap.existing(level);
        if (map == null) return count;
        int kept = 0;
        for (int i = 0; i < count; i++) {
            var site = map.siteAt(nodes[i].asBlockPos());
            if (site == null || site.owns(worker) || HomeEntry.within(from, site.origin))
                nodes[kept++] = nodes[i];
        }
        return kept;
    }

    /// Прерывает сон и ведёт жителя со стройки, отменяет старый маршрут обратно в дом.
    /// @param worker проверяемый житель
    /// @param level серверное измерение
    /// @param data данные работника или null для обычного жителя
    /// @return истина, пока выход занимает текущий такт поведения
    public static boolean leave(Villager worker, ServerLevel level, CompoundTag data) {
        var map = WalkingMap.existing(level);
        if (map == null) return false;
        var site = map.siteAt(worker.blockPosition());
        if (site == null || site.owns(worker)) {
            var path = worker.getNavigation().getPath();
            if (path != null && !path.isDone() && closed(worker, level, path.getNextNodePos()))
                worker.getNavigation().stop();
            return SiteExit.finish(worker, level, data);
        }
        if (data != null) {
            Resting.wake(worker, data);
            Activity.set(data, "moving");
        } else if (worker.isSleeping()) worker.stopSleeping();
        SiteExit.walk(worker, level, site.origin);
        SiteExit.doors(worker, level, data);
        return true;
    }
}
