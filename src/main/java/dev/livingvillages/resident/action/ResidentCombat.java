package dev.livingvillages.resident.action;

import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.safety.Melee;
import dev.livingvillages.resident.safety.Pursuit;
import dev.livingvillages.site.Territory;
import java.util.Comparator;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/// Выбирает угрозу для сопровождаемого и использует общие погоню и ближний удар.
final class ResidentCombat {
    private static final int GUARD_RADIUS = 12;

    static boolean canFight(Villager worker, LivingEntity target) {
        return target != worker && target.isAlive() && target.level() == worker.level() && worker.canAttack(target)
            && (!(target instanceof Player player) || !player.isCreative() && !player.isSpectator())
            && !worker.isAlliedTo(target);
    }

    static boolean protect(Villager worker, ServerLevel level, CompoundTag home, CompoundTag combat, LivingEntity ally,
                           Predicate<LivingEntity> allowed) {
        var enemy = threat(worker, level, ally, combat, allowed);
        if (enemy != null && attack(worker, level, home, combat, enemy)) return true;
        return ResidentMovement.follow(worker, level, home, combat, ally);
    }

    private static LivingEntity threat(Villager worker, ServerLevel level, LivingEntity ally, CompoundTag combat,
                                       Predicate<LivingEntity> allowed) {
        var recent = ally.getLastHurtByMob();
        if (recent != null && ally.tickCount - ally.getLastHurtByMobTimestamp() <= 100
            && allowed.test(recent) && nearAlly(worker, ally, recent)) return recent;
        long now = level.getGameTime();
        if (now < combat.getLongOr("guardScan", 0)) {
            var cached = level.getEntity(combat.getIntOr("guardThreat", -1));
            return cached instanceof Mob mob && mob.getTarget() == ally && allowed.test(mob) && nearAlly(worker, ally, mob) ? mob : null;
        }
        var enemy = level.getEntitiesOfClass(Mob.class, ally.getBoundingBox().inflate(GUARD_RADIUS),
            mob -> mob.getTarget() == ally && allowed.test(mob) && nearAlly(worker, ally, mob)).stream()
            .min(Comparator.comparingDouble(worker::distanceToSqr)).orElse(null);
        combat.putLong("guardScan", now + 10);
        combat.putInt("guardThreat", enemy == null ? -1 : enemy.getId());
        return enemy;
    }

    private static boolean nearAlly(Villager worker, LivingEntity ally, LivingEntity enemy) {
        return enemy != ally && canFight(worker, enemy) && ally.distanceToSqr(enemy) <= GUARD_RADIUS * GUARD_RADIUS;
    }

    static boolean attack(Villager worker, ServerLevel level, CompoundTag home, CompoundTag combat, LivingEntity target) {
        if (!canFight(worker, target)) return false;
        var pursuit = new Pursuit(worker, combat, level.getGameTime());
        if (!pursuit.available(target)) return false;
        Activity.set(home, "danger");
        worker.getLookControl().setLookAt(target);
        if (!Territory.enter(worker, level, target.blockPosition())) return true;
        var weapon = worker.getMainHandItem();
        double damage = weapon.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            .compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND);
        return Melee.engage(worker, level, home, target, weapon, (int)Math.round(Math.clamp(damage, 1, 2048)))
            || pursuit.follow(target, Territory.around(target.blockPosition()));
    }
}
