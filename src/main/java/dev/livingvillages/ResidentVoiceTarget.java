package dev.livingvillages;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/** Выбирает одного адресата по направлению взгляда, учитывая блоки и другие сущности. */
public final class ResidentVoiceTarget {
    private static final double MAX_DISTANCE = 10;

    private ResidentVoiceTarget() {}

    /**
     * Ищет доступного жителя на луче от глаз игрока в пределах 10 блоков.
     * @param player игрок в клиентском или серверном мире
     * @return выбранный житель или {@code null}, если взгляд перекрыт либо цели нет
     */
    public static Villager lookingAt(Player player) {
        return hit(player) instanceof net.minecraft.world.phys.EntityHitResult entity
            && entity.getEntity() instanceof Villager resident && available(player, resident) ? resident : null;
    }

    /**
     * Проверяет, можно ли продолжить разговор с уже выбранным жителем.
     * @param player говорящий игрок
     * @param resident ранее выбранный житель
     * @return находится ли житель в том же мире, в пределах 10 блоков и по прямой видимости
     */
    public static boolean available(Player player, Villager resident) {
        return player.level() == resident.level() && Worker.matches(resident) && resident.isAlive()
            && !resident.isSleeping() && !resident.isTrading() && player.distanceToSqr(resident) <= MAX_DISTANCE * MAX_DISTANCE
            && player.hasLineOfSight(resident);
    }

    static HitResult hit(Player player) {
        var eyes = player.getEyePosition();
        var direction = player.getLookAngle().scale(MAX_DISTANCE);
        var block = player.level().clip(new ClipContext(eyes, eyes.add(direction), ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, player));
        var end = block.getLocation();
        var area = player.getBoundingBox().expandTowards(end.subtract(eyes)).inflate(1);
        var hit = ProjectileUtil.getEntityHitResult(player, eyes, end, area,
            entity -> entity.isAlive() && !entity.isSpectator()
                && (entity.isPickable() || entity instanceof net.minecraft.world.entity.item.ItemEntity), eyes.distanceToSqr(end));
        return hit == null ? block : hit;
    }
}
