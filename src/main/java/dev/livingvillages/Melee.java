package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

/** Проверяет досягаемость и выполняет удар. Выбор оружия и пути остаётся за профессией. */
final class Melee {
    static final double REACH_SQUARED = 4;
    private Melee() {}

    static boolean engage(Villager resident, ServerLevel level, CompoundTag data, LivingEntity target,
                          ItemStack weapon, int damage) {
        WorkDisplay.show(resident, weapon);
        if (resident.distanceToSqr(target) > REACH_SQUARED || !resident.hasLineOfSight(target)) return false;
        resident.getNavigation().stop();
        long now = level.getGameTime();
        if (now >= data.getLongOr("attack", 0)) {
            resident.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            target.hurtServer(level, resident.damageSources().mobAttack(resident), weapon.isEmpty() ? 1 : damage);
            data.putLong("attack", now + 20);
        }
        return true;
    }
}
