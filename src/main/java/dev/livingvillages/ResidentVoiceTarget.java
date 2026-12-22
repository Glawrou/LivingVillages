package dev.livingvillages;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;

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
        var eyes = player.getEyePosition();
        var direction = player.getLookAngle().scale(MAX_DISTANCE);
        var end = player.level().clip(new ClipContext(eyes, eyes.add(direction), ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, player)).getLocation();
        var area = player.getBoundingBox().expandTowards(end.subtract(eyes)).inflate(1);
        var hit = ProjectileUtil.getEntityHitResult(player, eyes, end, area, Entity::isPickable, eyes.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof Villager resident && Worker.matches(resident)
            && resident.isAlive() && !resident.isSleeping() && !resident.isTrading() ? resident : null;
    }
}
