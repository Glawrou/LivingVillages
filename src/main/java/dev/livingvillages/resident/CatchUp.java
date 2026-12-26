package dev.livingvillages.resident;

import dev.livingvillages.forestry.Seedlings;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Schedule;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/// Догоняет незавершённую фоновую работу после возвращения жителя в активную область.
public final class CatchUp {
    private static final WeakHashMap<ServerLevel, Budget> BUDGETS = new WeakHashMap<>();
    private static final class Budget {
        private final LinkedHashSet<UUID> waiting = new LinkedHashSet<>();
        private final LinkedHashSet<UUID> admitted = new LinkedHashSet<>();
        private long tick = Long.MIN_VALUE;
        private int remaining;

        boolean acquire(long now, UUID owner) {
            if (tick != now) {
                tick = now;
                remaining = Math.clamp(Integer.getInteger("livingvillages.operations", 32), 1, 256);
                admitted.clear();
                while (remaining > 0 && !waiting.isEmpty()) {
                    admitted.add(waiting.removeFirst());
                    remaining--;
                }
            }
            if (admitted.remove(owner)) return true;
            if (remaining > 0) {
                remaining--;
                return true;
            }
            waiting.add(owner);
            return false;
        }
    }

    static long workingTicks(Schedule schedule, long from, long duration) {
        return before(schedule, from + duration) - before(schedule, from);
    }

    private static long before(Schedule schedule, long time) {
        long daily = schedule.hours() * 1000L;
        // Отсчитываем сутки от подъёма: смена с 05:00 пересекает игровой нулевой тик в 06:00.
        long sinceWake = time - (schedule.wake() - 6) * 1000L;
        return Math.floorDiv(sinceWake, 24000) * daily + Math.min(Math.floorMod(sinceWake, 24000), daily);
    }

    /// Сохраняет время, распорядок и условия мира для последующего расчёта пропущенных работ.
    /// @param data Сохраняемое состояние жителя.
    /// @param now Текущее время мира в игровых тактах.
    /// @param clock Время суточного цикла Minecraft в тактах.
    /// @param schedule Дневной распорядок рабочего.
    /// @param randomTicks Установленная в мире частота случайных тактов.
    public static void snapshot(CompoundTag data, long now, long clock, Schedule schedule, int randomTicks) {
        long elapsed = now - data.getLongOr("lastTick", now);
        if (elapsed > 20 && data.contains("plot")) {
            long duration = Math.min(elapsed - 1, 24000L * 365);
            long work = data.contains("grade") || data.contains("building") || data.contains("moving") ? duration
                : workingTicks(schedule, data.getLongOr("clock", clock) + 1, duration);
            data.putLong("pending", Math.min(24000L * 365, data.getLongOr("pending", 0) + work));
            Seedlings.accrue(data, duration, randomTicks);
        }
        data.putLong("lastTick", now);
        data.putLong("clock", clock);
    }

    /// Применяет следующий шаг накопленных работ после возвращения жителя в активный мир.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если обработка пропущенных работ заняла текущий такт.
    public static boolean run(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.contains("grade") || data.contains("clearing")) return false;
        long pending = data.getLongOr("pending", 0);
        if ((pending <= 0 && !data.contains("growthQueue")) || !data.contains("plot")) return false;
        if (data.getIntOr("tier", 0) == 0 && !data.contains("building")
            && data.getLongOr("bench", 0) != PlotLayout.of(data).bench().asLong()) return false;
        var plot = BlockPos.of(data.getLongOr("plot", 0));
        var area = Territory.around(plot);
        if (!area.loaded(level)) return false;
        var budget = BUDGETS.computeIfAbsent(level, ignored -> new Budget());
        if (!budget.acquire(level.getGameTime(), worker.getUUID())) return false;
        data.putBoolean("replay", true);
        try {
            Seedlings.step(level, data, area);
            if (pending <= 0) return true;
            long slice = Math.min(pending, 20);
            Worker.economy(worker, level, data, slice * Needs.speed(data));
            data.putLong("pending", pending - slice);
        } finally {
            data.remove("replay");
        }
        return true;
    }
}
