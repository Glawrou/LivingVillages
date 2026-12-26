package dev.livingvillages.resident;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.VillageHouse;
import dev.livingvillages.village.Villages;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

/// Временные пары существуют только пока оба участника доступны. Еда расходуется при рождении.
public final class Meetings {
    private static final class Date {
        private final UUID first;
        private final UUID second;
        private final VillageHouse.Vacancy place;
        private final long deadline;
        private int together;

        private Date(UUID first, UUID second, VillageHouse.Vacancy place, long deadline) {
            this.first = first;
            this.second = second;
            this.place = place;
            this.deadline = deadline;
        }

        private boolean offer(ServerLevel level, Villager donor, Villager partner, ItemStack food) {
            together++;
            if (together <= 10) WorkDisplay.show(donor, food.copyWithCount(1));
            else if (together <= 20) WorkDisplay.show(partner, food.copyWithCount(1));
            if (together == 20 || together == 30) {
                level.broadcastEntityEvent(donor, EntityEvent.LOVE_HEARTS);
                level.broadcastEntityEvent(partner, EntityEvent.LOVE_HEARTS);
            }
            return together >= 40;
        }
    }
    private final Map<UUID, Date> pairs = new HashMap<>();
    private final Map<UUID, Long> available = new HashMap<>();
    private final Set<VillageHouse.Vacancy> reserved = new HashSet<>();
    private final Villages villages;
    private long nextMatch;

    /// Создаёт службу встреч и заселения на основе реестра деревень.
    /// @param villages Реестр деревень измерения.
    public Meetings(Villages villages) { this.villages = villages; }

    /// Проверяет, зарезервировано ли свободное хозяйство встречей жителей.
    /// @param place Запись о свободном хозяйстве.
    /// @return true для зарезервированного жилья.
    public boolean reserved(VillageHouse.Vacancy place) { return reserved.contains(place); }

    /// Завершает встречу и освобождает её временные заявки.
    /// @param participant Идентификатор участника встречи.
    public void cancel(UUID participant) {
        available.remove(participant);
        var date = pairs.remove(participant);
        if (date == null) return;
        pairs.remove(date.first);
        pairs.remove(date.second);
        reserved.remove(date.place);
    }

    private static int food(Villager adult) {
        var bag = adult.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            if (bag.getItem(i).has(DataComponents.FOOD)) return i;
        }
        return -1;
    }

    /// Обновляет активные встречи на завершении серверного такта.
    /// @param level Серверное измерение.
    public void finishTick(ServerLevel level) {
        if (available.isEmpty() && pairs.isEmpty()) return;
        long now = level.getGameTime();
        available.values().removeIf(tick -> tick < now);
        if (!pairs.isEmpty()) {
            for (var date : new HashSet<>(pairs.values())) {
                if (now >= date.deadline || !available.containsKey(date.first) || !available.containsKey(date.second))
                    cancel(date.first);
            }
        }
        if (now < nextMatch || available.size() < 2) return;
        nextMatch = now + 20;
        var groups = new HashMap<String, List<Villager>>();
        for (var id : available.keySet()) {
            if (pairs.containsKey(id) || !(level.getEntity(id) instanceof Villager adult) || !adult.isAlive()) continue;
            var village = Worker.state(adult, level).getStringOr("village", "");
            groups.computeIfAbsent(village, ignored -> new ArrayList<>()).add(adult);
        }
        groups.forEach((village, adults) -> {
            if (adults.size() < 2) return;
            Collections.shuffle(adults, new Random(level.getRandom().nextLong()));
            for (var role : VillageHouse.Role.values()) {
                for (var place : villages.vacancies(village, role)) {
                    if (adults.size() < 2) return;
                    if (reserved(place) || !place.present(level)) continue;
                    var first = adults.stream().filter(v -> food(v) >= 0).findFirst().orElse(null);
                    if (first == null) return;
                    adults.remove(first);
                    var second = adults.removeFirst();
                    var date = new Date(first.getUUID(), second.getUUID(), place, now + 1200);
                    pairs.put(date.first, date);
                    pairs.put(date.second, date);
                    reserved.add(place);
                }
            }
        });
    }

    /// Продолжает движение жителя к месту встречи и обновляет состояние визита.
    /// @param adult Взрослый житель, участвующий во встрече.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если встреча заняла текущий такт.
    public boolean visit(Villager adult, ServerLevel level, CompoundTag data) {
        if (!data.contains("village") || data.getIntOr("tier", 0) < 1 || adult.isBaby() || adult.isSleeping()) return false;
        long now = level.getGameTime();
        available.put(adult.getUUID(), now);
        var date = pairs.get(adult.getUUID());
        if (date == null) return false;
        if (!(level.getEntity(date.first) instanceof Villager first) || !first.isAlive()
            || !(level.getEntity(date.second) instanceof Villager second) || !second.isAlive()
            || !villages.free(date.place) || !date.place.present(level)
            || available.getOrDefault(date.first, 0L) < now - 1 || available.getOrDefault(date.second, 0L) < now - 1) {
            cancel(adult.getUUID());
            return false;
        }
        Activity.set(data, "meeting");
        var bed = date.place.bed();
        if (!inside(adult, date.place.plot()) || !bed.closerToCenterThan(adult.position(), 2.5)) {
            if (adult.tickCount % 10 == 0) {
                adult.getNavigation().setRequiredPathLength((float)Math.clamp(Math.sqrt(
                    bed.distToCenterSqr(adult.position())) + 16, 48, 96));
                var path = adult.getNavigation().createPath(bed, 1);
                if (path == null || !path.canReach()) {
                    cancel(adult.getUUID());
                    return false;
                }
                adult.getNavigation().moveTo(path, Territory.speed(1));
            }
            return true;
        }
        var partner = adult == first ? second : first;
        adult.getLookControl().setLookAt(partner);
        if (!inside(partner, date.place.plot())) return true;
        if (adult.distanceToSqr(partner) > 2.25 || !adult.hasLineOfSight(partner)) {
            date.together = 0;
            adult.getNavigation().moveTo(partner, Territory.speed(0.8));
            return true;
        }
        adult.getNavigation().stop();
        if (adult == first) {
            var donor = food(first) >= 0 ? first : second;
            int slot = food(donor);
            var recipient = donor == first ? second : first;
            if (slot >= 0) {
                if (!date.offer(level, donor, recipient, donor.getInventory().getItem(slot))) return true;
                birth(level, date.place, donor, recipient, slot);
            }
            cancel(date.first);
        }
        return true;
    }

    private static boolean inside(Villager adult, BlockPos origin) {
        var pos = adult.blockPosition().subtract(origin);
        return pos.getX() >= 0 && pos.getX() < PlotLayout.SIZE && pos.getZ() >= 0 && pos.getZ() < PlotLayout.SIZE
            && pos.getY() >= -5 && pos.getY() <= 8;
    }

    private void birth(ServerLevel level, VillageHouse.Vacancy place, Villager donor, Villager partner, int slot) {
        var child = donor.getBreedOffspring(level, partner);
        if (child == null) return;
        child.setPos(partner.position());
        LivingVillages.appoint(child, place.role());
        var data = Worker.state(child, level);
        Routine.profile(child, data);
        int duration = (3 + level.getRandom().nextInt(3)) * 24000;
        child.setAge(-duration);
        data.putLong("adultAt", level.getOverworldClockTime() + duration);
        ItemStack meal = donor.getInventory().removeItem(slot, 1);
        if (meal.isEmpty()) return;
        if (!level.addFreshEntity(child)) {
            donor.getInventory().addItem(meal);
            return;
        }
        villages.settleResident(place, child.getUUID(), data);
    }
}
