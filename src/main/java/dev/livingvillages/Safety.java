package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import java.util.Comparator;
import java.util.Set;

final class Safety {
    private static final Set<EntityType<?>> DANGER = Set.of(EntityTypes.CREEPER, EntityTypes.WITHER, EntityTypes.ENDER_DRAGON);
    private static final Set<EntityType<?>> HOSTILE = Set.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON,
        EntityTypes.SPIDER, EntityTypes.PILLAGER);

    static boolean react(Villager worker, ServerLevel level, CompoundTag data) {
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
        if (worker.tickCount % 10 == 0) {
            int radius = Math.clamp(Integer.getInteger("livingvillages.radius", 12), 1, 32);
            var threat = level.getEntitiesOfClass(LivingEntity.class, worker.getBoundingBox().inflate(radius),
                e -> e.isAlive() && (DANGER.contains(e.getType()) || HOSTILE.contains(e.getType())
                || (e instanceof Player && now < data.getLongOr("until", 0)
                && e.getStringUUID().equals(data.getStringOr("attacker", "")))) && worker.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(e -> worker.distanceToSqr(e) - (DANGER.contains(e.getType()) ? 5000 : 0)));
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
        if (DANGER.contains(enemy.getType()) || worker.getHealth() <= Integer.getInteger("livingvillages.retreatHp", 4)
            || (enemy instanceof Player && !data.getBooleanOr("defend", false))) {
            var away = worker.position().subtract(enemy.position()).normalize().scale(8);
            var refuge = data.getIntOr("tier", 0) > 0 ? home.offset(5, 1, 5)
                : BlockPos.containing(worker.position().add(away));
            if (area.contains(refuge) && level.isLoaded(refuge)) area.approach(worker, refuge, 1.5);
            return true;
        }
        if (!area.contains(enemy.blockPosition())) return false;
        if (worker.distanceToSqr(enemy) > 4) {
            area.approach(worker, enemy.blockPosition(), 1.3);
        } else if (now >= data.getLongOr("attack", 0) && worker.hasLineOfSight(enemy)) {
            WorkDisplay.show(worker, Equipment.axe(data));
            worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            enemy.hurtServer(level, worker.damageSources().mobAttack(worker), Equipment.axe(data).isEmpty() ? 1 : 7);
            data.putLong("attack", now + 20);
        }
        return true;
    }
}
