package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;

/** Связывает серверные задачи лесоруба с обычным жителем и его сохранением. */
public final class Worker {
    private Worker() {}

    /** Принимает начинающего стрелодела на свободное место лучника у закреплённого за ним стола.
     * @param worker проверяемый житель
     * @param level его серверный мир
     * @return истина, если житель получил профессию, имя и место в доме
     */
    public static boolean recruitArcher(Villager worker, ServerLevel level) {
        if (!worker.getVillagerData().profession().is(VillagerProfession.FLETCHER)
            || worker.isBaby() || worker.getVillagerXp() != 0 || worker.getVillagerData().level() != 1
            || worker.isTrading() || worker.isSleeping()) return false;
        var brain = worker.getBrain();
        var site = brain.getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if (site == null || !site.dimension().equals(level.dimension()) || !level.isLoaded(site.pos())) return false;
        var plots = Plots.of(level);
        var place = plots.archerVacancy(site.pos());
        if (place == null || !place.stationPresent(level)) return false;
        var home = brain.getMemory(MemoryModuleType.HOME).orElse(null);
        if (home != null && (!home.dimension().equals(level.dimension()) || !home.pos().equals(place.bed()))) {
            worker.releasePoi(MemoryModuleType.HOME);
            brain.eraseMemory(MemoryModuleType.HOME);
        }
        worker.getNavigation().stop();
        LivingVillages.appoint(worker, place.role());
        var data = state(worker, level);
        Routine.profile(worker, data);
        plots.villages().settleResident(place, worker.getUUID(), data);
        return true;
    }

    /** Проверяет профессию жителя.
     * @param worker проверяемый житель
     * @return истина для лесоруба или лучника
     */
    public static boolean matches(Villager worker) {
        return LivingVillages.isWorker(worker) || LivingVillages.archer(worker);
    }

    /** Проверяет, мешает ли вертикальный люк шагу или попытке встать на его ребро.
     * @param level серверное измерение
     * @param feet предполагаемая позиция ног
     * @return истина, если на уровне опоры, ног или головы стоит вертикальный люк
     */
    public static boolean verticalTrapdoor(ServerLevel level, net.minecraft.core.BlockPos feet) {
        if (!level.isLoaded(feet)) return false;
        for (int dy = -1; dy <= 1; dy++) {
            var block = level.getBlockState(feet.above(dy));
            if (block.is(net.minecraft.tags.BlockTags.TRAPDOORS)
                && block.getValueOrElse(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, false))
                return true;
        }
        return false;
    }

    /** Возвращает дополнительную стоимость шага от нуля до 10 для поиска пути.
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
        Plots.invalidateStore(level, pos);
    }

    /** Помечает содержимое зарегистрированного сундука для пересчёта.
     * @param level серверное измерение
     * @param pos координаты изменённого сундука
     */
    public static void chestChanged(ServerLevel level, net.minecraft.core.BlockPos pos) {
        Plots.invalidateStore(level, pos);
    }

    /** Снимает назначение дежурного при смене типа поста или разрушении блока.
     * @param level серверное измерение
     * @param pos координаты изменённого блока
     * @param before прежнее состояние
     * @param after новое состояние
     */
    public static void postChanged(ServerLevel level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState before, net.minecraft.world.level.block.state.BlockState after) {
        if (before.getBlock() instanceof GuardPost || after.getBlock() instanceof GuardPost)
            Plots.of(level).posts().update(pos, after);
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

    /** Освобождает место жителя, сохраняет хозяйство лесоруба и оставляет рабочий топор.
     * @param worker погибший житель
     * @param level мир хозяйства
     */
    public static void died(Villager worker, ServerLevel level) {
        var data = state(worker, level);
        Access.closeLid(level, data, true);
        var villages = Plots.of(level).villages();
        villages.meetings().cancel(worker.getUUID());
        if (data.contains("adultAt")) {
            villages.release(worker.getUUID(), data);
            return;
        }
        if (LivingVillages.archer(worker)) {
            Plots.of(level).posts().release(worker.getStringUUID(), data);
            Plots.of(level).villages().release(worker.getUUID(), data);
            return;
        }
        SiteClearance.lead(worker, level, data, true);
        Plots.of(level).vacate(worker.getUUID(), data);
        var axe = Equipment.axe(data);
        if (!axe.isEmpty()) worker.spawnAtLocation(level, axe);
        data.remove("axe");
        worker.getInventory().clearContent();
    }

    /** Останавливает жителя для приветствия.
     * @param worker житель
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
     * @param worker житель
     * @param level его серверный мир
     */
    public static void tick(Villager worker, ServerLevel level) {
        var profiler = Profiler.get();
        profiler.push("livingvillages");
        try {
            CompoundTag data = state(worker, level);
            if (data.getIntOr("schema", 0) != 1) return;
            var plots = Plots.of(level);
            Recovery.check(worker, data, plots);
            Needs.recover(worker, data);
            Access.closeLid(level, data, false);
            Activity.set(data, "idle");
            if (ConstructionSite.leave(worker, level, data)) {
                plots.villages().meetings().cancel(worker.getUUID());
                return;
            }
            if (!data.contains("recovering") && DoorTraffic.waitForPassage(worker, level, data)) return;
            if (data.contains("adultAt") && Childhood.waiting(worker, level, data, plots)) return;
            GroundItems.nearby(worker, level, data);
            if (LivingVillages.archer(worker)) {
                new Archer(worker, level, data).tick(plots);
                return;
            }
            var inheritance = plots.inherit(worker.getUUID(), data, level);
            if (inheritance == Plots.Inheritance.OCCUPIED) {
                // Билет верстака остаётся за жильцом дома. Пришлый житель ищет другую работу.
                data.remove("bench");
                worker.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
                worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(),
                    net.minecraft.world.entity.npc.villager.VillagerProfession.NONE));
                worker.refreshBrain(level);
                return;
            }
            if (inheritance == Plots.Inheritance.WAITING) return;
            plots.villages().synchronize(level, worker.getUUID(), data);
            Resting.syncBed(worker, level, data);
            plots.walking().observe(level, worker, data);
            WorkDisplay.expire(worker, level.getGameTime());
            Territory.doors(worker, level, data);
            Territory.climb(worker);
            CatchUp.snapshot(data, level.getGameTime(), level.getOverworldClockTime(), Routine.profile(worker, data),
                level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.RANDOM_TICK_SPEED));
            if (data.contains("recovering")) {
                Recovery.rest(worker, level, data, Routine.bedtime(worker, level, data));
                return;
            }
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
            if (Routine.nightRest(worker, level, data, plots)) return;
            if (Safety.react(worker, level, data)) {
                Needs.interruptMeal(worker, level, data);
                plots.villages().meetings().cancel(worker.getUUID());
                Activity.set(data, level.isThundering() ? "sheltering" : "danger");
                return;
            }
            if (Needs.tick(worker, level, data)) {
                Activity.set(data, "eating");
                return;
            }
            if (data.contains("grade") || data.contains("building") || data.contains("moving")) {
                if (GroundItems.collect(worker, level, data, Territory.around(PlotLayout.of(data).origin()), 3)) return;
            } else {
                if (!Routine.bedtime(worker, level, data) && plots.villages().meetings().visit(worker, level, data)) return;
                if (!Routine.working(worker, level, data)) return;
            }
            Activity.set(data, "searching");
            if (!Territory.settle(worker, level, data)) return;
            if (PlotClearing.onPlot(worker, level, data)) return;
            var plot = net.minecraft.core.BlockPos.of(data.getLongOr("plot", 0));
            if (!data.contains("grade") && !Territory.moveBench(worker, level, data, plot)) return;
            economy(worker, level, data, Needs.speed(data));
        } finally {
            var data = state(worker, level);
            if (!DoorLane.steer(worker, level, data) && !data.contains("yieldTo") && !data.contains("recovering"))
                ResidentPassing.steer(worker, level);
            Activity.publish(worker, data);
            profiler.pop();
        }
    }
}
