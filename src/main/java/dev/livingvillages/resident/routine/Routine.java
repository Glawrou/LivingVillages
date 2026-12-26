package dev.livingvillages.resident.routine;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.navigation.DoorTraffic;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.safety.Safety;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;

/// Проводит общий такт распорядка и определяет готовность жителя к работе.
public final class Routine {
    /// Строит локализованное имя жителя из индексов имени и фамилии.
    /// @param first Индекс имени.
    /// @param last Индекс фамилии.
    /// @return Компонент имени для интерфейса Minecraft.
    public static Component name(int first, int last) {
        return Component.translatable("livingvillages.name",
            Component.translatable("livingvillages.first." + first),
            Component.translatable("livingvillages.last." + last));
    }

    /// Читает или создаёт индивидуальный распорядок жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    /// @return Параметры суточного распорядка.
    public static Schedule profile(Villager worker, CompoundTag data) {
        if (!data.contains("wake")) {
            var rng = worker.getRandom();
            data.putInt("wake", 5 + rng.nextInt(3));
            data.putBoolean("morningShift", true);
            data.putInt("hours", 6 + rng.nextInt(5));
            int earliest = Math.clamp(Integer.getInteger("livingvillages.bedtime", 21), 19, 22);
            data.putInt("bedtime", earliest + rng.nextInt(3));
            data.putInt("efficiency", 80 + rng.nextInt(21));
            data.putInt("first", rng.nextInt(8));
            data.putInt("last", rng.nextInt(8) + (LivingVillages.archer(worker) ? 8 : 0));
            worker.setCustomName(name(data.getIntOr("first", 0), data.getIntOr("last", 0)));
            worker.setCustomNameVisible(true);
        } else if (!data.getBooleanOr("morningShift", false)) {
            // Сохраняем индивидуальный разброс старого расписания и сдвигаем его один раз.
            data.putInt("wake", Math.clamp(data.getIntOr("wake", 8) - 2, 5, 7));
            data.putBoolean("morningShift", true);
        }
        return new Schedule(data.getIntOr("wake", 6), data.getIntOr("hours", 8),
            data.getIntOr("bedtime", 22), data.getIntOr("efficiency", 90));
    }

    /// Подготавливает состояние жителя для ожидания в укрытии.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    public static void shelter(Villager worker, CompoundTag data) {
        var origin = PlotLayout.of(data).origin();
        if (HomeEntry.enter(worker, data, origin, .8)
            || DoorTraffic.clearEntrance(worker, (ServerLevel)worker.level(), data)) {
            Activity.set(data, "going_home");
        } else {
            worker.getNavigation().stop();
            Activity.set(data, "resting");
        }
    }

    /// Проверяет время мира, используемое для ночного отдыха.
    /// @param level Серверное измерение.
    /// @return true ночью по игровым часам.
    public static boolean night(ServerLevel level) {
        int tick = Math.floorMod(level.getOverworldClockTime(), 24000);
        return tick >= 12000 && tick < 23000;
    }

    /// Продолжает ночной отдых дома или освобождает состояние отдыха.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param plots Реестр участков измерения.
    /// @return true, если ночной отдых занимает текущий такт.
    public static boolean nightRest(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
        if (!night(level) || data.getIntOr("tier", 0) < 1 || data.contains("moving")
            || data.contains("building") || data.contains("grade")) {
            data.remove("nightRest");
            data.remove("restSpot");
            return false;
        }
        if (!data.contains("nightRest")) {
            data.putBoolean("nightRest", true);
            data.remove("walkTo");
            data.remove("threat");
            data.remove("chasing");
            worker.getNavigation().stop();
            plots.villages().meetings().cancel(worker.getUUID());
        }
        var origin = PlotLayout.of(data).origin();
        if (data.contains("nap")) Resting.wake(worker, data);
        boolean inside = HomeEntry.arrived(worker, level, data) || worker.isSleeping() && !data.contains("floorSleep");
        if (inside && Safety.defendRoom(worker, level, data)) return true;
        boolean sleep = bedtime(worker, level, data);
        boolean eating = Needs.tick(worker, level, data, sleep || !inside, false);
        if (!inside) {
            if (data.contains("floorSleep")) Resting.wake(worker, data);
            Activity.set(data, "going_home");
            if (!HomeEntry.enter(worker, data, origin, 1)) worker.getNavigation().stop();
        } else if (eating) {
            Activity.set(data, "eating");
        } else if (sleep) {
            data.putBoolean("earlySleep", true);
            Resting.sleep(worker, level, data);
        } else {
            Resting.wake(worker, data);
            shelter(worker, data);
        }
        return true;
    }

    /// Проверяет, приходится ли текущее время на сон по распорядку жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true в периоде сна.
    public static boolean bedtime(Villager worker, ServerLevel level, CompoundTag data) {
        return profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.SLEEP
            || night(level) && (level.isRaining() || level.isThundering() || data.getBooleanOr("earlySleep", false));
    }

    /// Будит жителя, когда по распорядку пора выйти на работу.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public static void wakeForWork(Villager worker, ServerLevel level, CompoundTag data) {
        if (worker.getPose() != Pose.SLEEPING && !worker.isSleeping() && !data.contains("floorSleep")) return;
        if (profile(worker, data).at(level.getOverworldClockTime()) == Schedule.Activity.WORK && !bedtime(worker, level, data))
            Resting.wake(worker, data);
    }

    /// Проверяет рабочую смену с учётом встреч жителей.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param plots Реестр участков измерения.
    /// @return true, если житель готов работать.
    public static boolean workShift(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
        boolean meeting = !bedtime(worker, level, data) && plots.villages().meetings().visit(worker, level, data);
        return !meeting && working(worker, level, data);
    }

    /// Определяет, должна ли выполняться работа по текущему состоянию и времени.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true в рабочей смене при выполненных условиях.
    public static boolean working(Villager worker, ServerLevel level, CompoundTag data) {
        var activity = profile(worker, data).at(level.getOverworldClockTime());
        if (!night(level)) data.remove("earlySleep");
        if (bedtime(worker, level, data)) {
            if (night(level)) data.putBoolean("earlySleep", true);
            Activity.set(data, "sleeping");
            Resting.sleep(worker, level, data);
            return false;
        }
        if (activity == Schedule.Activity.LEISURE && data.getIntOr("tier", 0) > 0
            && (night(level) || level.isRaining())) {
            Resting.wake(worker, data);
            shelter(worker, data);
            return false;
        }
        if (activity == Schedule.Activity.LEISURE && Resting.nap(worker, level, data)) return false;
        Resting.wake(worker, data);
        var anchor = BlockPos.of(data.getLongOr("plot", data.getLongOr("bench", worker.blockPosition().asLong())));
        var area = Territory.around(anchor);
        if (activity == Schedule.Activity.WORK) {
            data.remove("walkTo");
            return !GroundItems.collect(worker, level, data, area, 3);
        }
        Stroll.advance(worker, level, data, area);
        return false;
    }
}
