package dev.livingvillages.trade;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.TradeHouseWork;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.DirtGathering;
import dev.livingvillages.stock.OrderSupplies;
import dev.livingvillages.village.Plots;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;

/// Назначает подготовленный заказ одному свободному строителю и возвращает его после прерывания.
public final class TradeOrders {
    /// Ищет состояние действий строителя по назначенному проекту.
    /// @param builder Житель, выполняющий строительное задание.
    /// @param level Серверное измерение.
    /// @param id Идентификатор записи.
    /// @return Состояние проекта или null, если задание отсутствует либо назначено другому строителю.
    public static CompoundTag assignedWork(Villager builder, ServerLevel level, String id) {
        if (id.isEmpty()) return null;
        var vacant = Plots.of(level).tradePlots().project(id);
        if (vacant != null) return owns(builder, vacant.work()) ? vacant.work() : null;
        UUID ownerId;
        try { ownerId = UUID.fromString(id); }
        catch (IllegalArgumentException invalid) { return null; }
        if (!(level.getEntity(ownerId) instanceof Villager owner) || !owner.isAlive()) return null;
        var project = owner.getPersistentData().getCompoundOrEmpty("livingvillages").getCompoundOrEmpty("tradeProject");
        return owns(builder, project) ? project : null;
    }

    /// Обновляет состояние закреплённого строительного задания.
    /// @param builder Житель, выполняющий строительное задание.
    /// @param level Серверное измерение.
    /// @param action Состояние текущих действий строителя.
    public static void keepAssignment(Villager builder, ServerLevel level, CompoundTag action) {
        String saved = action.getStringOr("tradeOrder", "");
        if (saved.isEmpty()) return;
        var vacant = Plots.of(level).tradePlots().project(saved);
        if (vacant != null && owns(builder, vacant.work())) {
            renew(level, vacant.work());
            Plots.of(level).tradePlots().saveProject(vacant, false);
        } else if (level.getEntity(UUID.fromString(saved)) instanceof Villager owner) {
            var project = Worker.state(owner, level).getCompoundOrEmpty("tradeProject");
            if (owns(builder, project)) renew(level, project);
        }
    }

    /// Продолжает исполнение задания ремесленного строительства.
    /// @param builder Житель, выполняющий строительное задание.
    /// @param level Серверное измерение.
    /// @param action Состояние текущих действий строителя.
    /// @return true, если задание заняло текущий такт.
    public static boolean advance(Villager builder, ServerLevel level, CompoundTag action) {
        var plots = Plots.of(level).tradePlots();
        var saved = action.getStringOr("tradeOrder", "");
        if (!saved.isEmpty()) {
            var vacancy = plots.project(saved);
            if (vacancy != null && owns(builder, vacancy.work())) {
                boolean complete = new TradeHouseWork(level, vacancy, builder).advance();
                boolean active = !complete && renew(level, vacancy.work());
                plots.saveProject(vacancy, complete);
                if (active) return true;
            } else if (level.getEntity(UUID.fromString(saved)) instanceof Villager owner && owner.isAlive()) {
                var project = Worker.state(owner, level).getCompoundOrEmpty("tradeProject");
                if (owns(builder, project) && builder.distanceToSqr(owner) < 96 * 96) {
                    if (new TradeHouseWork(level, owner, builder, project).advance())
                        Worker.state(owner, level).remove("tradeProject");
                    else if (renew(level, project)) return true;
                }
            }
            action.remove("tradeOrder");
            action.remove("tradeBreak");
            DirtGathering.finish(action);
        }
        if ((builder.tickCount + builder.getId()) % 40 != 0 || !action.contains("village")) return false;
        var demand = new HashMap<Item, Integer>();
        var village = action.getStringOr("village", "");
        var occupied = EnumSet.noneOf(Trade.class);
        var jobs = new ArrayList<>(level.getEntitiesOfClass(Villager.class, builder.getBoundingBox().inflate(64),
            resident -> resident.isAlive() && (LivingVillages.trade(resident) != null || TradeHousing.awaitingWheatHome(resident))));
        while (!jobs.isEmpty()) {
            var owner = jobs.remove(builder.getRandom().nextInt(jobs.size()));
            if (TradeHousing.awaitingWheatHome(owner)) {
                TradeHousing.detachOldOrder(owner, level);
                continue;
            }
            var data = Worker.state(owner, level);
            if (!village.equals(data.getStringOr("village", ""))) continue;
            if (data.contains("plot")) occupied.add(LivingVillages.trade(owner));
            if (!data.contains("tradeProject")) continue;
            var project = data.getCompoundOrEmpty("tradeProject");
            if (project.getBooleanOr("founder", false) && owner != builder
                && !Plots.of(level).villages().hasHouses(data.getStringOr("village", ""))) continue;
            if (!available(level, project)) continue;
            if (!new TradeHouseWork(level, owner, builder, project).canFund(demand)) continue;
            assign(builder, level, action, owner.getStringUUID(), project);
            return true;
        }
        plots.queueLegacyStations(village);
        for (var order : plots.projects(village)) {
            if (plots.discardUnstartedWheat(order, level.getGameTime())) continue;
            if (!available(level, order.work()) || !new TradeHouseWork(level, order, builder).canFund(demand)) continue;
            assign(builder, level, action, order.id().toString(), order.work());
            plots.saveProject(order, false);
            return true;
        }
        if (LivingVillages.isWorker(builder)) OrderSupplies.request(action, demand);
        TradeHousing.plan(builder, level, action, occupied);
        return false;
    }

    private static boolean owns(Villager builder, CompoundTag project) {
        return builder.getStringUUID().equals(project.getStringOr("builder", ""));
    }

    private static boolean renew(ServerLevel level, CompoundTag project) {
        if (project.getLongOr("retry", 0) > level.getGameTime()) {
            project.remove("lease");
            return false;
        }
        project.putLong("lease", level.getGameTime() + 200);
        return true;
    }

    private static boolean available(ServerLevel level, CompoundTag project) {
        return project.getLongOr("lease", 0) <= level.getGameTime()
            && project.getLongOr("retry", 0) <= level.getGameTime();
    }

    private static void assign(Villager builder, ServerLevel level, CompoundTag action, String id, CompoundTag project) {
        project.putString("builder", builder.getStringUUID());
        project.putLong("lease", level.getGameTime() + 200);
        action.putString("tradeOrder", id);
        Activity.set(action, "building");
        OrderSupplies.clear(action);
    }

    /// Сохраняет предложение о строительстве или улучшении ремесленного дома.
    /// @param data Сохраняемое состояние жителя.
    /// @param tier Уровень дома или оборудования.
    /// @param founder true, если предложение относится к основанию поселения.
    public static void offer(CompoundTag data, int tier, boolean founder) {
        if (tier == 0 || data.contains("tradeProject")) return;
        var project = new CompoundTag();
        project.putInt("from", data.getIntOr("tier", 0));
        project.putInt("target", tier);
        project.putBoolean("founder", founder);
        data.put("tradeProject", project);
    }
}
