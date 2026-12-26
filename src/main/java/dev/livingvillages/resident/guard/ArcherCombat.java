package dev.livingvillages.resident.guard;

import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkDisplay;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.safety.CreeperAvoidance;
import dev.livingvillages.resident.safety.EscapeRoute;
import dev.livingvillages.resident.safety.Melee;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/// Удерживает цель во время отхода и выбирает оружие по реальному запасу в сумке.
record ArcherCombat(Villager archer, ServerLevel level, CompoundTag data, Territory area) {
    private static final int SAFE_RANGE = 6;

    boolean fight(boolean onPost) {
        boolean armed = canShoot();
        var danger = CreeperAvoidance.update(archer, level, armed);
        if (danger != null) {
            if (!data.contains("avoidingCreeper")) {
                data.putBoolean("avoidingCreeper", true);
                data.remove("avoidRetry");
                data.remove("enemy");
                data.remove("enemyId");
            }
            Resting.wake(archer, data);
            Needs.interruptMeal(archer, level, data);
            WorkDisplay.show(archer, ItemStack.EMPTY);
            Activity.set(data, "avoiding_creeper");
            new EscapeRoute(archer, level, data, area).backAway(danger, onPost);
            return true;
        }
        if (data.contains("avoidingCreeper")) {
            data.remove("avoidingCreeper");
            data.remove("avoidRetry");
            archer.getNavigation().stop();
        }
        var enemy = target(onPost, armed);
        if (enemy == null) return false;
        Resting.wake(archer, data);
        Needs.interruptMeal(archer, level, data);
        Activity.set(data, "danger");
        archer.getLookControl().setLookAt(enemy, 40, 40);
        if (enemy instanceof Creeper && (tooClose(enemy) || !canShoot())) {
            WorkDisplay.show(archer, ItemStack.EMPTY);
            new EscapeRoute(archer, level, data, area).backAway(enemy.blockPosition(), onPost);
            return true;
        }
        if (canShoot()) shoot(enemy, onPost);
        else melee(enemy, onPost);
        return true;
    }

    private boolean canShoot() {
        var bag = archer.getInventory();
        return bag.countItem(Items.BOW) > 0 && bag.countItem(Items.ARROW) > 0;
    }

    private boolean tooClose(LivingEntity enemy) {
        return archer.distanceToSqr(enemy) < SAFE_RANGE * SAFE_RANGE;
    }

    private boolean eligible(LivingEntity enemy, boolean onPost) {
        if (enemy == null || enemy instanceof Villager || !enemy.isAlive() || !archer.canAttack(enemy)) return false;
        if (enemy instanceof Creeper)
            return canShoot() && (tooClose(enemy) || area.contains(enemy.blockPosition())
                && archer.distanceToSqr(enemy) <= 225) && archer.hasLineOfSight(enemy);
        if (!area.contains(enemy.blockPosition())) return false;
        if (!onPost) return true;
        if (enemy instanceof Mob mob && mob.getTarget() instanceof Villager other && other != archer
            && archer.getLastHurtByMob() != enemy) return false;
        if (canShoot() && archer.distanceToSqr(enemy) <= 225 && archer.hasLineOfSight(enemy)) return true;
        var center = BlockPos.of(data.getLongOr("post", 0));
        return Math.abs(center.getX() - enemy.getBlockX()) <= 3
            && Math.abs(center.getZ() - enemy.getBlockZ()) <= 3 && Math.abs(center.getY() + 1 - enemy.getBlockY()) <= 2;
    }

    private LivingEntity target(boolean onPost, boolean armed) {
        var previous = level.getEntity(data.getIntOr("enemy", -1));
        if (armed && archer.tickCount % 3 == 0) {
            var close = level.getEntitiesOfClass(Creeper.class, archer.getBoundingBox().inflate(SAFE_RANGE),
                e -> e.isAlive() && tooClose(e) && archer.hasLineOfSight(e)).stream()
                .min(Comparator.comparingDouble(e -> archer.distanceToSqr(e))).orElse(null);
            if (close != null && close != previous) {
                remember(close);
                return close;
            }
        }
        if (previous instanceof LivingEntity enemy && enemy.getStringUUID().equals(data.getStringOr("enemyId", ""))) {
            if (eligible(enemy, onPost)) return enemy;
            if (enemy.isDeadOrDying() && enemy instanceof Enemy) {
                data.putLong("lootUntil", level.getGameTime() + 200);
                data.putLong("lootCheckAfter", level.getGameTime() + 30);
            }
            archer.getNavigation().stop();
        }
        data.remove("enemy");
        if (archer.tickCount % 5 != 0 && archer.getLastHurtByMob() == null) return null;
        var range = archer.getBoundingBox().inflate(16);
        LivingEntity target = archer.getLastHurtByMob();
        if (!eligible(target, onPost)) {
            target = level.getEntitiesOfClass(LivingEntity.class, range,
                e -> e instanceof Enemy && eligible(e, onPost) && archer.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(e -> archer.distanceToSqr(e))).orElse(null);
        }
        if (target == null && !onPost) {
            for (var villager : level.getEntitiesOfClass(Villager.class, range)) {
                var attacker = villager.getLastHurtByMob();
                if (eligible(attacker, false)) {
                    target = attacker;
                    break;
                }
            }
        }
        if (target != null) remember(target);
        return target;
    }

    private void remember(LivingEntity target) {
        data.putInt("enemy", target.getId());
        data.putString("enemyId", target.getStringUUID());
        data.remove("avoidRetry");
        archer.getNavigation().stop();
    }

    private void retreat(LivingEntity enemy) {
        var away = archer.position().subtract(enemy.position()).horizontal().normalize().scale(8);
        var dest = BlockPos.containing(archer.position().add(away));
        if (area.contains(dest) && level.isLoaded(dest))
            area.approach(archer, TerrainSurface.above(level, dest.getX(), dest.getZ()), 1.4);
        else area.approach(archer, PlotLayout.of(data).origin(), 1.4);
    }

    private void shoot(LivingEntity enemy, boolean onPost) {
        var bow = new ItemStack(Items.BOW);
        WorkDisplay.show(archer, bow);
        if (!archer.hasLineOfSight(enemy) || archer.distanceToSqr(enemy) > 225) {
            approach(enemy, onPost);
            return;
        }
        if (!onPost && tooClose(enemy)) retreat(enemy);
        else archer.getNavigation().stop();
        if (level.getGameTime() < data.getLongOr("attack", 0)) return;
        var ammo = archer.getInventory().removeItemType(Items.ARROW, 1);
        if (ammo.isEmpty()) return;
        var arrow = new Arrow(level, archer, ammo, bow);
        double x = enemy.getX() - archer.getX();
        double z = enemy.getZ() - archer.getZ();
        double y = enemy.getY(0.33) - arrow.getY() + Math.hypot(x, z) * 0.2;
        Projectile.spawnProjectileUsingShoot(arrow, level, ammo, x, y, z, 1.6f, 4f);
        if (archer.getInventory().countItem(Items.ARROW) == 0) data.remove("nextSupplies");
        archer.playSound(SoundEvents.ARROW_SHOOT, 1, 1);
        data.putLong("attack", level.getGameTime() + 30);
    }

    private void approach(LivingEntity enemy, boolean onPost) {
        if (!onPost) {
            area.approach(archer, enemy.blockPosition(), 1.3);
            return;
        }
        var post = BlockPos.of(data.getLongOr("post", 0));
        var nav = archer.getNavigation();
        var path = nav.createPath(enemy.blockPosition(), 1);
        if (area.canReach(path, (i, pos) -> EscapeRoute.withinPost(post, pos))) nav.moveTo(path, Territory.speed(1.3));
        else nav.stop();
    }

    private void melee(LivingEntity enemy, boolean onPost) {
        boolean sword = archer.getInventory().countItem(Items.WOODEN_SWORD) > 0;
        var weapon = sword ? new ItemStack(Items.WOODEN_SWORD) : ItemStack.EMPTY;
        if (!Melee.engage(archer, level, data, enemy, weapon, 4)) approach(enemy, onPost);
    }
}
