package dev.livingvillages.stock;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.RouteCooldown;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.action.ResidentMovement;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/// Организует встречу с владельцем и выдачу припасов из личного сундука.
public final class SupplyVisits {
    /// Продолжает запрос указанного предмета из запасов деревни.
    /// @param guest Житель, запрашивающий припасы.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param item Предмет, участвующий в операции.
    /// @param count Количество предметов.
    /// @return true, если получение припасов заняло текущий такт.
    public static boolean request(Villager guest, ServerLevel level, CompoundTag data, Item item, int count) {
        return request(guest, level, data, List.of(item), count, false);
    }

    /// Запрашивает один из подходящих инструментов в деревне.
    /// @param guest Житель, запрашивающий припасы.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param alternatives Список приемлемых инструментов.
    /// @return true, если визит за инструментом занял текущий такт.
    public static boolean requestTool(Villager guest, ServerLevel level, CompoundTag data, List<Item> alternatives) {
        return request(guest, level, data, alternatives, 1, false);
    }

    /// Запрашивает припасы только у лесоруба.
    /// @param guest Житель, запрашивающий припасы.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param item Предмет, участвующий в операции.
    /// @param count Количество предметов.
    /// @return true, если визит за припасами занял текущий такт.
    public static boolean requestFromLumberjack(Villager guest, ServerLevel level, CompoundTag data, Item item, int count) {
        return request(guest, level, data, List.of(item), count, true);
    }

    private static boolean request(Villager guest, ServerLevel level, CompoundTag data, List<Item> alternatives, int count, boolean lumberjack) {
        if (alternatives.isEmpty() || receivingGuest(guest, level, data)
            || level.getGameTime() < data.getLongOr("visitRetry", 0)) return false;
        var request = new LinkedHashMap<Item, Integer>();
        for (var item : alternatives) {
            if (guest.getInventory().canAddItem(new ItemStack(item))) request.put(item, count);
        }
        if (request.isEmpty()) return false;
        var plots = Plots.of(level);
        var stock = plots.villages().stock();
        var village = data.getStringOr("village", "");
        var sources = stock.find(level, village, request, pos -> available(guest, level, data, pos)
            && (!lumberjack || level.getEntity(PersonalStorage.owner(level, pos)) instanceof Villager owner
                && LivingVillages.isWorker(owner)));
        for (var source : sources) {
            if (collect(guest, level, data, source, guest.getInventory(), 1)) return true;
        }
        return false;
    }

    /// Проверяет, можно ли использовать сундук как источник припасов для визита.
    /// @param guest Житель, запрашивающий припасы.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param pos Позиция блока в мире.
    /// @return true, если источник доступен с учётом владельца и предыдущих попыток.
    public static boolean available(Villager guest, ServerLevel level, CompoundTag data, BlockPos pos) {
        if (receivingGuest(guest, level, data)) return false;
        var owner = PersonalStorage.owner(level, pos);
        if (owner == null || !new RouteCooldown(data, "workshopVisitRoutes", level.getGameTime()).allows(pos)) return false;
        if (owner.equals(guest.getUUID())) return true;
        var donor = donor(level, owner, guest);
        if (donor == null) return false;
        var state = Worker.state(donor, level);
        return !visiting(guest, level, state) || state.getLongOr("minerVisitStore", Long.MIN_VALUE) == pos.asLong();
    }

    /// Ведёт гостя к источнику припасов и переносит нужные материалы в его контейнер.
    /// @param guest Житель, запрашивающий припасы.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param source Источник материалов.
    /// @param bag Инвентарь, из которого забирают или в который передают припасы.
    /// @param speed Множитель скорости движения.
    /// @return true, если получение припасов заняло текущий такт.
    public static boolean collect(Villager guest, ServerLevel level, CompoundTag data, VillageStock.Source source,
            Container bag, double speed) {
        if (receivingGuest(guest, level, data)) return false;
        var pos = source.pos();
        var owner = PersonalStorage.owner(level, pos);
        var stock = Plots.of(level).villages().stock();
        var village = data.getStringOr("village", "");
        var retries = new RouteCooldown(data, "workshopVisitRoutes", level.getGameTime());
        if (owner == null || !retries.allows(pos)) return false;
        if (owner.equals(guest.getUUID())) {
            Activity.set(data, "collecting");
            if (!Access.chest(guest, data, pos, speed)) {
                if (data.getLongOr("unreachable", Long.MIN_VALUE) != pos.asLong()) return true;
                retries.defer(pos);
                return false;
            }
            var taken = stock.transfer(level, village, source, bag);
            if (taken.isEmpty()) retries.defer(pos);
            else WorkDisplay.show(guest, taken);
            return !taken.isEmpty();
        }
        return fromOwner(guest, level, data, source, bag, owner, stock, village, retries);
    }

    private static boolean fromOwner(Villager guest, ServerLevel level, CompoundTag data, VillageStock.Source source,
            Container bag, UUID owner, VillageStock stock, String village, RouteCooldown retries) {
        var donor = donor(level, owner, guest);
        if (donor == null) return false;
        var donorData = Worker.state(donor, level);
        if (!visiting(guest, level, donorData)) {
            if (guest.getStringUUID().equals(donorData.getStringOr("minerGuest", ""))
                && source.pos().asLong() == donorData.getLongOr("minerVisitStore", Long.MIN_VALUE)) {
                endVisit(donorData);
                retries.defer(source.pos());
                return false;
            }
            Activity.set(data, "collecting");
            if (!Territory.enter(guest, level, donor.blockPosition())) return approaching(guest, level, data, source.pos());
            if (guest.distanceToSqr(donor) > 9 || !guest.hasLineOfSight(donor)) {
                if (!HomeEntry.enter(guest, data, donorData, donor.blockPosition(), 1))
                    Access.beside(guest, data, donor.blockPosition(), Territory.around(donor.blockPosition()));
                return approaching(guest, level, data, source.pos());
            }
            Resting.wake(donor, donorData);
            donorData.putString("minerGuest", guest.getStringUUID());
            donorData.putLong("minerVisitStore", source.pos().asLong());
            donorData.putLong("minerVisitUntil", level.getGameTime() + 600);
            donorData.remove("minerVisitReady");
            data.putString("supplyHost", donor.getStringUUID());
            data.remove("visitApproach");
        }
        if (!source.pos().equals(BlockPos.of(donorData.getLongOr("minerVisitStore", 0)))) return false;
        Activity.set(data, "collecting");
        if (!donorData.getBooleanOr("minerVisitReady", false) || guest.distanceToSqr(donor) > 9 || !guest.hasLineOfSight(donor)) {
            follow(guest, level, data, donor, donorData);
            return true;
        }
        var taken = stock.transfer(level, village, source, bag);
        endVisit(donorData);
        data.remove("supplyHost");
        data.remove("workshopFollow");
        if (!taken.isEmpty()) {
            WorkDisplay.show(guest, taken);
            return true;
        }
        retries.defer(source.pos());
        return false;
    }

    private static void follow(Villager guest, ServerLevel level, CompoundTag data, Villager donor, CompoundTag donorData) {
        if (!guest.hasLineOfSight(donor)) {
            if (!HomeEntry.enter(guest, data, donorData, donor.blockPosition(), 1))
                Access.reach(guest, data, donor.blockPosition(), Territory.around(donor.blockPosition()), 1);
            return;
        }
        var route = data.getCompoundOrEmpty("workshopFollow");
        ResidentMovement.follow(guest, level, data, route, donor);
        data.put("workshopFollow", route);
    }

    private static void endVisit(CompoundTag donor) {
        donor.remove("minerVisitUntil");
        donor.remove("minerGuest");
        donor.remove("minerVisitStore");
        donor.remove("minerVisitReady");
    }

    private static boolean approaching(Villager guest, ServerLevel level, CompoundTag data, BlockPos store) {
        long now = level.getGameTime();
        var approach = data.getCompoundOrEmpty("visitApproach");
        var feet = guest.blockPosition();
        var last = BlockPos.of(approach.getLongOr("feet", feet.asLong()));
        if (approach.getLongOr("store", Long.MIN_VALUE) != store.asLong() || last.distSqr(feet) >= 4) {
            approach.putLong("store", store.asLong());
            approach.putLong("feet", feet.asLong());
            approach.putLong("until", now + 200);
            data.put("visitApproach", approach);
        }
        if (now < approach.getLongOr("until", 0)) return true;
        guest.getNavigation().stop();
        data.remove("visitApproach");
        new RouteCooldown(data, "workshopVisitRoutes", now).defer(store);
        data.putLong("visitRetry", now + 100);
        return false;
    }

    private static Villager donor(ServerLevel level, UUID owner, Villager guest) {
        if (!(level.getEntity(owner) instanceof Villager donor) || !donor.isAlive() || !Worker.matches(donor))
            return null;
        var state = Worker.state(donor, level);
        long until = state.getLongOr("minerVisitUntil", 0);
        return resting(donor, level, state) && !followingHost(donor, level, state)
            && (until <= level.getGameTime() || visiting(guest, level, state))
            ? donor : null;
    }

    private static boolean followingHost(Villager guest, ServerLevel level, CompoundTag data) {
        String hostId = data.getStringOr("supplyHost", "");
        if (hostId.isEmpty()) return false;
        var host = visitor(level, hostId);
        if (host != null && visiting(guest, level, Worker.state(host, level))) return true;
        data.remove("supplyHost");
        return false;
    }

    private static boolean receivingGuest(Villager donor, ServerLevel level, CompoundTag data) {
        return data.getLongOr("minerVisitUntil", 0) > level.getGameTime() && resting(donor, level, data)
            && visitor(level, data.getStringOr("minerGuest", "")) != null;
    }

    private static Villager visitor(ServerLevel level, String id) {
        if (id.isEmpty()) return null;
        try {
            var entity = level.getEntity(UUID.fromString(id));
            return entity instanceof Villager villager && villager.isAlive() ? villager : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static boolean visiting(Villager guest, ServerLevel level, CompoundTag state) {
        return state.getLongOr("minerVisitUntil", 0) > level.getGameTime()
            && guest.getStringUUID().equals(state.getStringOr("minerGuest", ""));
    }

    /// Продолжает сопровождение гостя к складу хозяина.
    /// @param donor Хозяин запасов, ведущий гостя.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если сопровождение заняло текущий такт.
    public static boolean escort(Villager donor, ServerLevel level, CompoundTag data) {
        if (data.getLongOr("minerVisitUntil", 0) <= level.getGameTime() || !resting(donor, level, data)) return false;
        var visitor = visitor(level, data.getStringOr("minerGuest", ""));
        if (visitor == null) {
            endVisit(data);
            return false;
        }
        var pos = BlockPos.of(data.getLongOr("minerVisitStore", 0));
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CHEST)) {
            endVisit(data);
            return false;
        }
        Activity.set(data, "collecting");
        if (donor.distanceToSqr(visitor) > 8 * 8) {
            donor.getNavigation().stop();
            data.remove("minerVisitReady");
        } else if (Access.chest(donor, data, pos, 1)) data.putBoolean("minerVisitReady", true);
        else {
            data.remove("minerVisitReady");
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == pos.asLong()) {
                new RouteCooldown(Worker.state(visitor, level), "workshopVisitRoutes", level.getGameTime()).defer(pos);
                endVisit(data);
                return false;
            }
        }
        return true;
    }

    private static boolean resting(Villager donor, ServerLevel level, CompoundTag data) {
        return (!donor.isSleeping() || data.contains("nap")) && !data.contains("building") && !data.contains("moving") && !data.contains("grade")
            && !data.contains("tradeOrder") && !data.contains("recovering") && !data.contains("eating")
            && !data.getCompoundOrEmpty("tradeProject").contains("phase")
            && (LivingVillages.archer(donor) || !Routine.bedtime(donor, level, data));
    }
}
