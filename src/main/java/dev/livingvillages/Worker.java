package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;

/** Связывает серверные задачи лесоруба с обычным жителем и его сохранением. */
public final class Worker {
    private Worker() {}

    /** Проверяет профессию жителя.
     * @param worker проверяемый житель
     * @return истина для лесоруба
     */
    public static boolean matches(Villager worker) {
        return LivingVillages.isWorker(worker);
    }

    /** Возвращает дополнительную стоимость шага от нуля до 8 для поиска пути.
     * @param level серверное измерение
     * @param feet клетка на уровне ног
     * @return штраф за менее предпочтительную поверхность
     */
    public static float walkingCost(ServerLevel level, net.minecraft.core.BlockPos feet) {
        var map = WalkingMap.existing(level);
        return map == null ? 0 : map.cost(feet);
    }

    /** Помечает устаревшие клетки уже обследованной местности без загрузки чанков.
     * @param level серверное измерение
     * @param pos изменённый блок
     */
    public static void terrainChanged(ServerLevel level, net.minecraft.core.BlockPos pos) {
        WalkingMap.invalidate(level, pos);
    }

    static CompoundTag state(Villager worker, ServerLevel level) {
        CompoundTag root = worker.getPersistentData();
        if (!root.contains("livingvillages")) {
            CompoundTag data = new CompoundTag();
            data.putInt("schema", 1);
            data.putString("task", "idle");
            data.putString("biome", level.getBiome(worker.blockPosition()).getRegisteredName());
            worker.getBrain().getMemory(MemoryModuleType.JOB_SITE)
                .ifPresent(site -> data.putLong("bench", site.pos().asLong()));
            root.put("livingvillages", data);
        }
        return root.getCompoundOrEmpty("livingvillages");
    }

    /** Освобождает цели, сохраняет хозяйство и оставляет рабочий топор.
     * @param worker погибший лесоруб
     * @param level мир хозяйства
     */
    public static void died(Villager worker, ServerLevel level) {
        var data = state(worker, level);
        SiteClearance.lead(worker, level, data, true);
        Plots.of(level).vacate(worker.getUUID(), data);
        var axe = Equipment.axe(data);
        if (!axe.isEmpty()) worker.spawnAtLocation(level, axe);
        data.remove("axe");
        worker.getInventory().clearContent();
    }

    /** Останавливает жителя для приветствия.
     * @param worker лесоруб
     * @param level серверный мир
     * @param player нажавший на жителя игрок
     */
    public static void greet(Villager worker, ServerLevel level, Player player) {
        worker.getNavigation().stop();
        CompoundTag data = state(worker, level);
        data.putInt("visitor", player.getId());
        data.putLong("resume", level.getGameTime() + Integer.getInteger("livingvillages.greetingTicks", 40));
    }

    static Workshop workshop(Villager worker, ServerLevel level, CompoundTag data) {
        var plans = Blueprint.series(data);
        return new Workshop(worker, level, data, plans.wood(), new LumberjackProduction(data, plans));
    }

    static void economy(Villager worker, ServerLevel level, CompoundTag data, long ticks) {
        if (data.contains("grade")) {
            Activity.set(data, "grading");
            Groundwork.advance(worker, level, data, ticks);
            return;
        }
        long buildingTicks = data.getBooleanOr("replay", false) ? ticks * 100 / Needs.speed(data) : 100;
        if (!workshop(worker, level, data).advance(ticks, buildingTicks)) new Forestry(worker, level, data).advance(ticks);
    }

    /** Выполняет один такт поведения и обновляет сохранённое состояние.
     * @param worker лесоруб
     * @param level его серверный мир
     */
    public static void tick(Villager worker, ServerLevel level) {
        var profiler = Profiler.get();
        profiler.push("livingvillages");
        try {
            CompoundTag data = state(worker, level);
            if (data.getIntOr("schema", 0) != 1) return;
            Activity.set(data, "idle");
            var plots = Plots.of(level);
            plots.inherit(worker.getUUID(), data, level);
            plots.walking().observe(level, worker, data);
            WorkDisplay.expire(worker, level.getGameTime());
            Workshop.close(worker, level, data);
            Territory.doors(worker, level, data);
            Territory.climb(worker);
            CatchUp.snapshot(data, level.getGameTime(), level.getOverworldClockTime(), Routine.profile(worker, data),
                level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.RANDOM_TICK_SPEED));
            if (FireResponse.react(worker, level, data)) return;
            if (SiteClearance.lead(worker, level, data, false)) return;
            if (data.contains("benchTarget")) {
                BenchMove.advance(worker, level, data);
                return;
            }
            if (data.contains("stationCargo")) {
                workshop(worker, level, data).advance(100);
                return;
            }
            if (CatchUp.run(worker, level, data)) return;
            if (data.getLongOr("resume", 0) > level.getGameTime()
                && level.getEntity(data.getIntOr("visitor", -1)) instanceof Player player) {
                Activity.set(data, "greeting");
                worker.getLookControl().setLookAt(player, 30, 30);
                return;
            }
            if (Safety.react(worker, level, data)) {
                Activity.set(data, level.isThundering() ? "sheltering" : "danger");
                return;
            }
            if (Needs.tick(worker, level, data)) {
                Activity.set(data, "eating");
                return;
            }
            if (data.contains("grade") || data.contains("building") || data.contains("moving")) {
                if (GroundItems.collect(worker, level, data, Territory.around(PlotLayout.of(data).origin()), 3)) return;
            } else if (!Routine.working(worker, level, data)) return;
            Activity.set(data, "searching");
            if (!Territory.settle(worker, level, data)) return;
            if (PlotClearing.onPlot(worker, level, data)) return;
            var plot = net.minecraft.core.BlockPos.of(data.getLongOr("plot", 0));
            if (!data.contains("grade") && !Territory.moveBench(worker, level, data, plot)) return;
            economy(worker, level, data, Needs.speed(data));
        } finally {
            Activity.publish(worker, state(worker, level));
            profiler.pop();
        }
    }
}
