package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import java.util.Comparator;

/** Прерывает обычные занятия при потере половины здоровья и возобновляет их после полного лечения. */
final class Recovery {
    static void check(Villager worker, CompoundTag data, Plots plots) {
        if (data.contains("recovering")) {
            if (worker.getHealth() >= worker.getMaxHealth()) finish(worker, data);
        } else if (!data.contains("adultAt") && worker.getHealth() * 2 <= worker.getMaxHealth()) {
            begin(worker, data, plots);
        }
    }

    static void rest(Villager worker, ServerLevel level, CompoundTag data, boolean bedtime) {
        var origin = BlockPos.of(data.getLongOr("plot", data.getLongOr("bench", worker.blockPosition().asLong())));
        boolean housed = data.getIntOr("tier", 0) > 0 && !data.contains("packed") && !data.contains("moving");
        boolean indoors = housed && HomeEntry.arrived(worker, level, data);
        BlockPos threat = danger(worker, level, origin, indoors);
        if (threat != null) {
            Resting.wake(worker, data);
            Needs.interruptMeal(worker, level, data);
            Activity.set(data, "retreating");
            new EscapeRoute(worker, level, data, Territory.around(origin)).backAway(threat, false);
            return;
        }
        if (!bedtime && worker.getPose() == net.minecraft.world.entity.Pose.SLEEPING) Resting.wake(worker, data);
        if (housed && !indoors && !worker.isSleeping()) {
            Activity.set(data, "retreating");
            if (HomeEntry.enter(worker, data, origin, 1.5)) return;
        }
        if (Needs.tick(worker, level, data, worker.isSleeping(), false)) {
            Activity.set(data, "eating");
        } else if (indoors && bedtime) {
            Resting.sleep(worker, level, data);
        } else {
            if (indoors) Routine.shelter(worker, data);
            else worker.getNavigation().stop();
            Activity.set(data, "recovering");
        }
    }

    private static BlockPos danger(Villager worker, ServerLevel level, BlockPos origin, boolean indoors) {
        if (indoors) CreeperAvoidance.clear(worker);
        else {
            var creeper = CreeperAvoidance.update(worker, level, false);
            if (creeper != null) return creeper;
        }
        var attacker = worker.getLastHurtByMob();
        return level.getEntitiesOfClass(LivingEntity.class, worker.getBoundingBox().inflate(12),
            e -> e.isAlive() && (e instanceof Enemy || e == attacker)
                && (!indoors || HomeEntry.indoors(level, origin, e.blockPosition())) && worker.hasLineOfSight(e))
            .stream().min(Comparator.comparingDouble(e -> worker.distanceToSqr(e)))
            .map(LivingEntity::blockPosition).orElse(null);
    }

    private static void begin(Villager worker, CompoundTag data, Plots plots) {
        data.putBoolean("recovering", true);
        plots.posts().leaveForTreatment(worker.getStringUUID(), data);
        for (String key : new String[]{"enemy", "enemyId", "threat", "threatUuid", "chasing", "avoidRetry",
            "avoidingCreeper", "yieldTo", "yieldDoor", "yieldUntil", "walkTo"})
            data.remove(key);
        worker.getNavigation().stop();
        if (!data.contains("eating")) WorkDisplay.show(worker, ItemStack.EMPTY);
        plots.villages().meetings().cancel(worker.getUUID());
    }

    private static void finish(Villager worker, CompoundTag data) {
        data.remove("recovering");
        data.remove("avoidRetry");
        worker.getNavigation().stop();
        CreeperAvoidance.clear(worker);
    }
}
