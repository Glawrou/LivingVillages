package dev.livingvillages.resident.safety;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.trade.Trade;
import java.util.Comparator;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/// Проверяет опасности вокруг жителя и переключает его на безопасное поведение.
public final class Safety {
    private static final Set<EntityType<?>> DANGER = Set.of(EntityTypes.CREEPER, EntityTypes.WITHER, EntityTypes.ENDER_DRAGON);
    private static final Set<EntityType<?>> HOSTILE = Set.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON,
        EntityTypes.SPIDER, EntityTypes.PILLAGER);

    /// Проверяет угрозу внутри дома и запускает реакцию жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если житель отреагировал на угрозу.
    public static boolean defendRoom(Villager worker, ServerLevel level, CompoundTag data) {
        if (Trade.of(data) == Trade.WHEAT_FARMER || worker.tickCount % 10 != 0) return false;
        for (var enemy : level.getEntitiesOfClass(LivingEntity.class, worker.getBoundingBox().inflate(2),
            e -> HOSTILE.contains(e.getType()) && e.isAlive() && worker.distanceToSqr(e) <= Melee.REACH_SQUARED
                && HomeEntry.indoors(level, data, e.blockPosition()) && worker.hasLineOfSight(e))) {
            Resting.wake(worker, data);
            Needs.interruptMeal(worker, level, data);
            Activity.set(data, "danger");
            return Melee.engage(worker, level, data, enemy, weapon(worker, data), 7);
        }
        return false;
    }

    /// Проверяет окружающие угрозы и переключает поведение на подходящую реакцию.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если реакция заняла текущий такт.
    public static boolean react(Villager worker, ServerLevel level, CompoundTag data) {
        long now = level.getGameTime();
        var home = BlockPos.of(data.getLongOr("plot", data.getLongOr("bench", worker.blockPosition().asLong())));
        var area = Territory.around(home);
        if (worker.getLastHurtByMob() instanceof Player player
            && worker.getLastHurtByMobTimestamp() != data.getIntOr("hit", -1)) {
            data.putInt("hit", worker.getLastHurtByMobTimestamp());
            data.putBoolean("defend", player.getStringUUID().equals(data.getStringOr("attacker", ""))
                && now < data.getLongOr("until", 0));
            data.putString("attacker", player.getStringUUID());
            data.putLong("until", now + 1200);
        }
        var pursuit = new Pursuit(worker, data, now);
        if (worker.tickCount % 10 == 0) {
            int radius = Math.clamp(Integer.getInteger("livingvillages.radius", 12), 1, 32);
            var threat = level.getEntitiesOfClass(LivingEntity.class, worker.getBoundingBox().inflate(radius),
                e -> e.isAlive() && (DANGER.contains(e.getType()) || HOSTILE.contains(e.getType())
                || (e instanceof Player && now < data.getLongOr("until", 0)
                && e.getStringUUID().equals(data.getStringOr("attacker", ""))))
                && (retreat(data, e) || area.contains(e.blockPosition()) && pursuit.available(e))
                && worker.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(e -> worker.distanceToSqr(e) - (DANGER.contains(e.getType()) ? 5000 : 0)));
            if (threat.isEmpty() && data.contains("chasing")
                && level.getEntity(data.getIntOr("threat", -1)) instanceof LivingEntity lost
                && lost.getStringUUID().equals(data.getStringOr("chasing", ""))) pursuit.abandon(lost);
            data.putInt("threat", threat.map(Entity::getId).orElse(-1));
            data.putString("threatUuid", threat.map(Entity::getStringUUID).orElse(""));
        }
        var entity = level.getEntity(data.getIntOr("threat", -1));
        if (!(entity instanceof LivingEntity enemy) || !enemy.isAlive()
            || !enemy.getStringUUID().equals(data.getStringOr("threatUuid", ""))
            || enemy.getType() == EntityTypes.ENDERMAN) {
            if (!level.isThundering() || Routine.bedtime(worker, level, data)) return false;
            if (data.getIntOr("tier", 0) > 0 && !data.contains("moving")) {
                Routine.shelter(worker, data);
                return true;
            }
            if (worker.tickCount % 20 == 0) area.approach(worker, home.offset(5, 1, 5), 1);
            return true;
        }
        Resting.wake(worker, data);
        if (retreat(data, enemy)) {
            data.remove("chasing");
            var away = worker.position().subtract(enemy.position()).normalize().scale(8);
            var refuge = data.getIntOr("tier", 0) > 0 ? home.offset(5, 1, 5)
                : BlockPos.containing(worker.position().add(away));
            if (area.contains(refuge) && level.isLoaded(refuge)) area.approach(worker, refuge, 1.5);
            return true;
        }
        if (!area.contains(enemy.blockPosition())) return pursuit.abandon(enemy);
        if (!Melee.engage(worker, level, data, enemy, weapon(worker, data), 7)) {
            return pursuit.follow(enemy, area);
        }
        data.remove("chasing");
        return true;
    }

    private static net.minecraft.world.item.ItemStack weapon(Villager worker, CompoundTag data) {
        if (LivingVillages.trade(worker) != Trade.MINER) return Equipment.axe(data);
        return new net.minecraft.world.item.ItemStack(Items.WOODEN_SWORD,
            Math.min(1, worker.getInventory().countItem(Items.WOODEN_SWORD)));
    }

    private static boolean retreat(CompoundTag data, LivingEntity enemy) {
        return Trade.of(data) == Trade.WHEAT_FARMER || DANGER.contains(enemy.getType())
            || enemy instanceof Player && !data.getBooleanOr("defend", false);
    }
}
