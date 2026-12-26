package dev.livingvillages.resident;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.BenchMove;
import dev.livingvillages.construction.Blueprint;
import dev.livingvillages.construction.ConstructionSite;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.forestry.Forestry;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DoorLane;
import dev.livingvillages.navigation.DoorTraffic;
import dev.livingvillages.navigation.WalkingMap;
import dev.livingvillages.resident.action.ResidentOrders;
import dev.livingvillages.resident.guard.Archer;
import dev.livingvillages.resident.guard.GuardPost;
import dev.livingvillages.resident.routine.GroundItems;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.resident.safety.FireResponse;
import dev.livingvillages.resident.safety.Safety;
import dev.livingvillages.resident.voice.ResidentVoiceConversations;
import dev.livingvillages.resident.voice.ResidentVoiceTarget;
import dev.livingvillages.site.Groundwork;
import dev.livingvillages.site.PlotClearing;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.site.SiteSurvey;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.LumberjackProduction;
import dev.livingvillages.stock.SupplyVisits;
import dev.livingvillages.stock.Workshop;
import dev.livingvillages.trade.TradeHousing;
import dev.livingvillages.trade.TradeOrders;
import dev.livingvillages.trade.TradeResident;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;

/// Связывает серверные задачи профессий с обычным жителем и его сохранением.
@net.neoforged.fml.common.EventBusSubscriber(modid = "livingvillages")
public final class Worker {
    private Worker() {}

    /// Принимает начинающего стрелодела на свободное место лучника у закреплённого за ним стола.
    /// @param worker проверяемый житель
    /// @param level его серверный мир
    /// @return истина, если житель получил профессию, имя и место в доме
    public static boolean recruitArcher(Villager worker, ServerLevel level) {
        if (!worker.getVillagerData().profession().is(VillagerProfession.FLETCHER)
            || worker.isBaby() || worker.getVillagerXp() != 0 || worker.getVillagerData().level() != 1
            || worker.isTrading() || worker.isSleeping()) return false;
        var brain = worker.getBrain();
        var site = Workplace.assigned(worker, level).orElse(null);
        if (site == null || !level.isLoaded(site)) return false;
        var plots = Plots.of(level);
        var place = plots.archerVacancy(site);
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

    /// Проверяет профессию жителя.
    /// @param worker проверяемый житель
    /// @return истина для жителя с профессией мода
    public static boolean matches(Villager worker) {
        return LivingVillages.isWorker(worker) || LivingVillages.archer(worker) || LivingVillages.trade(worker) != null;
    }

    /// Проверяет, сохранена ли у жителя старая привязка заказа на дом.
    /// @param worker проверяемый житель
    /// @return истина, если за жителем закреплён заказ или поиск участка
    public static boolean awaitingWheatHome(Villager worker) {
        return TradeHousing.awaitingWheatHome(worker);
    }

    /// Выбирает серверное поведение жителя и освобождает устаревшие рабочие места безработных.
    /// @param worker проверяемый житель
    /// @param level его серверный мир
    /// @return истина, если тактом управляет мод
    public static boolean handles(Villager worker, ServerLevel level) {
        if (awaitingWheatHome(worker)) TradeHousing.detachOldOrder(worker, level);
        if (matches(worker)) return true;
        Workplace.releaseOldCandidate(worker, level);
        return (worker.tickCount + worker.getId()) % 10 == 0
            && (recruitArcher(worker, level) || TradeHousing.recruit(worker, level));
    }

    /// Проверяет, мешает ли вертикальный люк шагу или попытке встать на его ребро.
    /// @param level серверное измерение
    /// @param feet предполагаемая позиция ног
    /// @return истина, если на уровне опоры, ног или головы стоит вертикальный люк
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

    /// Возвращает дополнительную стоимость шага от нуля до 10 для поиска пути.
    /// @param level серверное измерение
    /// @param feet клетка на уровне ног
    /// @return штраф за менее предпочтительную поверхность
    public static float walkingCost(ServerLevel level, net.minecraft.core.BlockPos feet) {
        var map = WalkingMap.existing(level);
        return map == null ? 0 : map.cost(level, feet);
    }

    /// Возвращает стоимость шага для узлов ходьбы, дверей и мест рядом с водой или огнём.
    /// @param level серверное измерение
    /// @param node проверяемый узел маршрута
    /// @return дополнительная стоимость шага от нуля до десяти
    public static float walkingCost(ServerLevel level, net.minecraft.world.level.pathfinder.Node node) {
        return WalkingMap.scored(node.type) ? walkingCost(level, node.asBlockPos()) : 0;
    }

    /// Помечает устаревшие клетки уже обследованной местности без загрузки чанков.
    /// @param level серверное измерение
    /// @param pos изменённый блок
    public static void terrainChanged(ServerLevel level, net.minecraft.core.BlockPos pos) {
        WalkingMap.invalidate(level, pos);
        Plots.invalidateStore(level, pos);
    }

    /// Помечает содержимое зарегистрированного сундука для пересчёта.
    /// @param level серверное измерение
    /// @param pos координаты изменённого сундука
    public static void chestChanged(ServerLevel level, net.minecraft.core.BlockPos pos) {
        Plots.invalidateStore(level, pos);
    }

    /// Снимает назначение дежурного при смене типа поста или разрушении блока.
    /// @param level серверное измерение
    /// @param pos координаты изменённого блока
    /// @param before прежнее состояние
    /// @param after новое состояние
    public static void postChanged(ServerLevel level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState before, net.minecraft.world.level.block.state.BlockState after) {
        if (before.getBlock() instanceof GuardPost || after.getBlock() instanceof GuardPost)
            Plots.of(level).posts().update(pos, after);
    }

    /// Читает и при необходимости подготавливает серверное состояние работника.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @return Изменяемое состояние работника.
    public static CompoundTag state(Villager worker, ServerLevel level) {
        CompoundTag root = worker.getPersistentData();
        if (!root.contains("livingvillages")) {
            CompoundTag data = new CompoundTag();
            data.putInt("schema", 1);
            data.putString("task", "idle");
            data.putString("biome", level.getBiome(worker.blockPosition()).getRegisteredName());
            Workplace.remember(worker, level, data);
            root.put("livingvillages", data);
        }
        var data = root.getCompoundOrEmpty("livingvillages");
        Blueprint.migrateCatalog(data);
        return data;
    }

    /// Освобождает место жителя, сохраняет хозяйство лесоруба и оставляет рабочий топор.
    /// @param worker погибший житель
    /// @param level мир хозяйства
    public static void died(Villager worker, ServerLevel level) {
        var data = state(worker, level);
        ResidentDiagnostics.order(worker, level, ResidentDiagnostics.Severity.WARNING, "resident_died", "activity=" + Activity.action(data));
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
        if (awaitingWheatHome(worker)) {
            TradeHousing.detachOldOrder(worker, level);
            return;
        }
        if (LivingVillages.trade(worker) != null) {
            var plots = Plots.of(level);
            plots.tradePlots().vacate(worker.getUUID(), data);
            plots.release(worker.getUUID());
            return;
        }
        SiteClearance.lead(worker, level, data, true);
        Plots.of(level).vacate(worker.getUUID(), data);
        var axe = Equipment.axe(data);
        if (!axe.isEmpty()) worker.spawnAtLocation(level, axe);
        data.remove("axe");
        worker.getInventory().clearContent();
    }

    /// Останавливает жителя для приветствия.
    /// @param worker житель
    /// @param level серверный мир
    /// @param player нажавший на жителя игрок
    public static void greet(Villager worker, ServerLevel level, Player player) {
        if (ResidentVoiceTarget.asleep(worker)) return;
        worker.getNavigation().stop();
        CompoundTag data = state(worker, level);
        data.putInt("visitor", player.getId());
        data.putLong("resume", level.getGameTime() + Integer.getInteger("livingvillages.greetingTicks", 40));
    }

    /// Применяет помощь подъёму и обновляет двери на текущем маршруте.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public static void prepareMovement(Villager worker, ServerLevel level, CompoundTag data) {
        WorkDisplay.expire(worker, level.getGameTime());
        Territory.doors(worker, level, data);
        Territory.climb(worker);
    }

    /// Проверяет и продолжает текущий период восстановления.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если восстановление занимает текущий такт.
    public static boolean recovering(Villager worker, ServerLevel level, CompoundTag data) {
        if (!data.contains("recovering")) return false;
        Recovery.rest(worker, level, data, Routine.bedtime(worker, level, data));
        return true;
    }

    static boolean greeting(Villager worker, ServerLevel level, CompoundTag data) {
        if (ResidentVoiceTarget.asleep(worker) || data.getLongOr("resume", 0) <= level.getGameTime()
            || !(level.getEntity(data.getIntOr("visitor", -1)) instanceof Player player)) return false;
        Activity.set(data, "greeting");
        worker.getLookControl().setLookAt(player, 30, 30);
        return true;
    }

    @net.neoforged.bus.api.SubscribeEvent
    static void wakeAfterHit(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Villager worker && worker.level() instanceof ServerLevel level
            && matches(worker) && ResidentVoiceTarget.asleep(worker) && event.getSource().getEntity() instanceof Player
            && event.getHealthDamage() > 0 && worker.isAlive()) Resting.wake(worker, state(worker, level));
    }

    static boolean dangerOrMeal(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
        if (Safety.react(worker, level, data)) {
            Needs.interruptMeal(worker, level, data);
            plots.villages().meetings().cancel(worker.getUUID());
            Activity.set(data, level.isThundering() ? "sheltering" : "danger");
            return true;
        }
        if (!Needs.tick(worker, level, data)) return false;
        if (data.contains("eating")) Activity.set(data, "eating");
        return true;
    }

    /// Даёт приоритет отдыху, еде, приветствиям и реакции на опасность.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param plots Реестр участков измерения.
    /// @return true, если другой вид поведения занял текущий такт.
    public static boolean outsideWork(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
        if (greeting(worker, level, data) || Routine.nightRest(worker, level, data, plots)) return true;
        Routine.wakeForWork(worker, level, data);
        return dangerOrMeal(worker, level, data, plots);
    }

    /// Создаёт рабочий контекст мастерской лесоруба.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return Мастерская с текущими запасами, рецептурой и состоянием.
    public static Workshop workshop(Villager worker, ServerLevel level, CompoundTag data) {
        var plans = Blueprint.series(data);
        return new Workshop(worker, level, data, plans.wood(), new LumberjackProduction(data, plans));
    }

    /// Выполняет хозяйственный цикл лесоруба.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param ticks Длительность в игровых тактах.
    public static void economy(Villager worker, ServerLevel level, CompoundTag data, long ticks) {
        if (data.contains("grade")) {
            Activity.set(data, "grading");
            Groundwork.advance(worker, level, data, ticks);
            return;
        }
        long buildingTicks = data.getBooleanOr("replay", false) ? ticks * 100 / Needs.speed(data) : 100;
        if (!workshop(worker, level, data).advance(ticks, buildingTicks)) new Forestry(worker, level, data).advance(ticks);
    }

    /// Выполняет один такт поведения и обновляет сохранённое состояние.
    /// @param worker житель
    /// @param level его серверный мир
    public static void tick(Villager worker, ServerLevel level) {
        var profiler = Profiler.get();
        profiler.push("livingvillages");
        try {
            CompoundTag data = state(worker, level);
            if (data.getIntOr("schema", 0) != 1) return;
            if (data.contains("earlySleep") && !Routine.night(level)) data.remove("earlySleep");
            var plots = Plots.of(level);
            Recovery.check(worker, data, plots);
            Needs.recover(worker, data);
            Access.closeLid(level, data, false);
            Activity.set(data, "idle");
            var speaker = ResidentVoiceConversations.listener(worker, level);
            if (speaker != null) {
                if (recovering(worker, level, data) || Safety.react(worker, level, data)
                    || LivingVillages.isWorker(worker) && FireResponse.react(worker, level, data)) {
                    ResidentVoiceConversations.interrupt(speaker);
                    if (Activity.action(data).equals("idle")) Activity.set(data, "danger");
                } else {
                    WorkDisplay.expire(worker, level.getGameTime());
                    worker.getNavigation().stop();
                    worker.getLookControl().setLookAt(speaker, 30, 30);
                    Activity.set(data, "listening");
                    if (worker.tickCount % 20 == 0) TradeOrders.keepAssignment(worker, level, data);
                }
                return;
            }
            if (ConstructionSite.leave(worker, level, data)) {
                plots.villages().meetings().cancel(worker.getUUID());
                return;
            }
            if (!data.contains("recovering") && DoorTraffic.waitForPassage(worker, level, data)) return;
            plots.walking().observe(level, worker, data);
            if (ResidentOrders.tick(worker, level, data)) return;
            if (data.contains("adultAt") && Childhood.waiting(worker, level, data, plots)) return;
            GroundItems.nearby(worker, level, data);
            if (LivingVillages.archer(worker)) {
                new Archer(worker, level, data).tick(plots);
                return;
            }
            var trade = LivingVillages.trade(worker);
            if (trade != null) {
                new TradeResident(worker, level, data, trade).tick(plots);
                return;
            }
            var inheritance = plots.inherit(worker.getUUID(), data, level);
            if (inheritance == Plots.Inheritance.OCCUPIED) {
                ResidentDiagnostics.order(worker, level, ResidentDiagnostics.Severity.WARNING, "workplace_lost", "reason=occupied");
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
            if (worker.tickCount % 20 == 0 && data.contains("plot") && data.getIntOr("tier", 0) > 0) {
                var home = new TradePlots.Home(PlotLayout.of(data).origin(), PlotLayout.SIZE);
                SiteClearance.maintainGrass(level, data, java.util.List.of(home));
            }
            Resting.syncBed(worker, level, data);
            prepareMovement(worker, level, data);
            CatchUp.snapshot(data, level.getGameTime(), level.getOverworldClockTime(), Routine.profile(worker, data),
                level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.RANDOM_TICK_SPEED));
            if (recovering(worker, level, data)) return;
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
            if (outsideWork(worker, level, data, plots)) return;
            if (SupplyVisits.escort(worker, level, data)) return;
            if (data.getIntOr("tier", 0) > 0 && !data.contains("grade") && !data.contains("building")
                && !data.contains("moving") && TradeOrders.advance(worker, level, data)) return;
            if (data.contains("grade") || data.contains("building") || data.contains("moving")) {
                if (GroundItems.collect(worker, level, data, Territory.around(PlotLayout.of(data).origin()), 3)) return;
            } else {
                if (!Routine.workShift(worker, level, data, plots)) return;
            }
            Activity.set(data, "searching");
            if (!SiteSurvey.settle(worker, level, data)) return;
            if (PlotClearing.onPlot(worker, level, data)) return;
            var plot = net.minecraft.core.BlockPos.of(data.getLongOr("plot", 0));
            if (!data.contains("grade") && !BenchMove.prepare(level, data, plot)) return;
            economy(worker, level, data, Needs.speed(data));
        } catch (RuntimeException failure) {
            ResidentDiagnostics.failure(worker, level, failure);
            throw failure;
        } finally {
            var data = state(worker, level);
            if (!Activity.action(data).equals("listening") && !DoorLane.steer(worker, level, data)
                && !data.contains("yieldTo") && !data.contains("recovering"))
                ResidentPassing.steer(worker, level);
            Activity.publish(worker, data);
            ResidentDiagnostics.observe(worker, level, data);
            profiler.pop();
        }
    }
}
