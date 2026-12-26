package dev.livingvillages.resident.routine;

import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.Territory;
import java.util.Comparator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/// Подбирает доступные предметы с земли с учётом владельца, границ и места в сумке.
public final class GroundItems {
    private static boolean eligible(Villager worker, ItemEntity item, Territory area, int radius) {
        return item.isAlive() && !item.hasPickUpDelay() && !item.getItem().isEmpty()
            && (item.getTarget() == null || worker.getUUID().equals(item.getTarget()))
            && area.contains(item.blockPosition()) && worker.distanceToSqr(item) <= radius * radius
            && worker.getInventory().canAddItem(item.getItem());
    }

    /// Подбирает доступные предметы в непосредственной близости от жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    public static void nearby(Villager worker, ServerLevel level, CompoundTag data) {
        if (worker.isSleeping() || (worker.tickCount + worker.getId()) % 3 != 0) return;
        var area = Territory.around(worker.blockPosition());
        for (var item : level.getEntitiesOfClass(ItemEntity.class, worker.getBoundingBox().inflate(3),
            e -> eligible(worker, e, area, 3))) {
            if (visible(worker, level, item)) take(worker, data, item);
        }
    }

    private static boolean visible(Villager worker, ServerLevel level, ItemEntity item) {
        return level.clip(new ClipContext(worker.getEyePosition(), item.getBoundingBox().getCenter(),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, worker)).getType() == HitResult.Type.MISS;
    }

    private static void take(Villager worker, CompoundTag data, ItemEntity item) {
        var stack = item.getItem();
        var left = worker.getInventory().addItem(stack.copy());
        int count = stack.getCount() - left.getCount();
        if (count <= 0) return;
        if (left.isEmpty()) {
            worker.take(item, count);
            item.discard();
        } else item.setItem(left);
        if (worker.getInventory().getItems().stream().noneMatch(s -> s.isEmpty()))
            data.putBoolean("full", true);
    }

    /// Ищет предметы и при необходимости ведёт к ним жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param area Рабочая область или подсистема, для которой выполняется операция.
    /// @param radius Радиус поиска предметов в блоках.
    /// @return true, если подбор занимает текущий такт.
    public static boolean collect(Villager worker, ServerLevel level, CompoundTag data, Territory area, int radius) {
        return collect(worker, level, data, area, radius, true);
    }

    /// Подбирает доступные предметы в указанной области без отдельного маршрута.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param area Рабочая область или подсистема, для которой выполняется операция.
    /// @param radius Радиус поиска предметов в блоках.
    /// @return true, если удалось забрать предметы.
    public static boolean collectNow(Villager worker, ServerLevel level, CompoundTag data, Territory area, int radius) {
        return collect(worker, level, data, area, radius, false);
    }

    private static boolean collect(Villager worker, ServerLevel level, CompoundTag data, Territory area, int radius,
            boolean staggered) {
        long now = level.getGameTime();
        if (staggered && !data.contains("pickupId") && (worker.tickCount + worker.getId()) % 10 != 0) return false;
        ItemEntity item;
        if (data.contains("pickupId")) {
            var entity = level.getEntity(data.getIntOr("pickupId", -1));
            if (!(entity instanceof ItemEntity found) || !eligible(worker, found, area, radius)
                || now >= data.getLongOr("pickupUntil", 0)) {
                forget(data, now);
                return false;
            }
            item = found;
        } else {
            int skip = data.getLongOr("skipUntil", 0) > now ? data.getIntOr("skipItem", -1) : -1;
            item = level.getEntitiesOfClass(ItemEntity.class, worker.getBoundingBox().inflate(radius),
                    e -> e.getId() != skip && eligible(worker, e, area, radius)).stream()
                .min(Comparator.comparingDouble(e -> worker.distanceToSqr(e))).orElse(null);
            if (item == null) return false;
            data.putInt("pickupId", item.getId());
            data.putLong("pickupUntil", now + 140);
            data.remove("itemPath");
        }
        var nav = worker.getNavigation();
        Activity.set(data, "picking_up");
        if (worker.distanceToSqr(item) <= 1.44 && visible(worker, level, item)) {
            nav.stop();
            take(worker, data, item);
            forget(data, now);
            return true;
        }
        if (now < data.getLongOr("itemPath", 0) && !nav.isDone()) return true;
        var path = nav.createPath(item.blockPosition(), 0);
        if (path == null || !path.canReach()) path = nav.createPath(item.blockPosition(), 1);
        if (area.canReach(path) && !path.getTarget().equals(worker.blockPosition())
            && nav.moveTo(path, Territory.speed(radius == 9 ? .8 : 1))) {
            data.putLong("itemPath", now + 15);
            return true;
        }
        forget(data, now);
        return false;
    }

    private static void forget(CompoundTag data, long now) {
        data.putInt("skipItem", data.getIntOr("pickupId", -1));
        data.putLong("skipUntil", now + 80);
        data.remove("pickupId");
        data.remove("pickupUntil");
        data.remove("itemPath");
    }
}
