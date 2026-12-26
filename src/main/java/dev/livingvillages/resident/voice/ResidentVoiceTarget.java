package dev.livingvillages.resident.voice;

import dev.livingvillages.resident.Worker;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/// Выбирает одного адресата по направлению взгляда, учитывая блоки и другие сущности.
public final class ResidentVoiceTarget {
    private static final double GAZE_DISTANCE = 10;
    static final int LISTEN_DISTANCE_SQUARED = 9;
    /// Длительность ожидания речи в наносекундах.
    public static final long SILENCE_NANOS = java.time.Duration.ofSeconds(10).toNanos();

    private ResidentVoiceTarget() {}

    /// Ищет доступного жителя на луче от глаз игрока в пределах трёх блоков.
    /// @param player игрок в клиентском или серверном мире
    /// @return выбранный житель или {@code null}, если взгляд перекрыт либо цели нет
    public static Villager lookingAt(Player player) {
        var resident = recordingTarget(player);
        return resident != null && available(player, resident) ? resident : null;
    }

    /// Находит жителя, которого игрок рассматривает в зоне взаимодействия.
    /// @param player Игрок, для которого выполняется операция.
    /// @return Подходящий житель или null.
    public static Villager inspecting(Player player) {
        var resident = recordingTarget(player);
        return resident != null && reachable(player, resident, GAZE_DISTANCE * GAZE_DISTANCE) ? resident : null;
    }

    private static Villager recordingTarget(Player player) {
        return hit(player) instanceof net.minecraft.world.phys.EntityHitResult entity
            && entity.getEntity() instanceof Villager resident ? resident : null;
    }

    /// Проверяет, можно ли продолжить разговор с уже выбранным жителем.
    /// @param player говорящий игрок
    /// @param resident ранее выбранный житель
    /// @return бодрствует ли житель в том же мире, в пределах трёх блоков и по прямой видимости
    public static boolean available(Player player, Villager resident) {
        return reachable(player, resident, LISTEN_DISTANCE_SQUARED);
    }

    private static boolean reachable(Player player, Villager resident, double rangeSquared) {
        return player.level() == resident.level() && Worker.matches(resident) && resident.isAlive()
            && !asleep(resident) && !resident.isTrading() && player.distanceToSqr(resident) <= rangeSquared
            && player.hasLineOfSight(resident);
    }

    /// Проверяет состояние сна жителя.
    /// @param resident Житель, участвующий в операции.
    /// @return true во время сна на кровати или на полу.
    public static boolean asleep(Villager resident) { return resident.isSleeping() || resident.getPose() == Pose.SLEEPING; }

    static HitResult hit(Player player) {
        var eyes = player.getEyePosition();
        var direction = player.getLookAngle().scale(GAZE_DISTANCE);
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
