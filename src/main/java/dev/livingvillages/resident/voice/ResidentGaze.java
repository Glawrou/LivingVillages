package dev.livingvillages.resident.voice;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/// Хранит последние подтверждённые сервером цели взгляда одного игрока.
public final class ResidentGaze {
    private static final long MIN_FOCUS = Duration.ofSeconds(1).toNanos();
    private static final long MAX_AGE = Duration.ofSeconds(30).toNanos();
    private static final long MAX_SAMPLE_GAP = Duration.ofMillis(250).toNanos();
    private static final int CAPACITY = 8;

    /// Сохранённая цель взгляда игрока для команды жителю.
    /// @param pos Выбранная позиция блока или существа.
    /// @param block Сохранённое состояние выбранного блока или null.
    /// @param entity Идентификатор выбранного существа или null.
    /// @param kind Категория цели.
    /// @param id Идентификатор типа цели.
    /// @param face Выбранная грань блока или null.
    public record Target(BlockPos pos, BlockState block, UUID entity, String kind, String id, Direction face) {
        String describe() {
            return kind + " " + id + " at (" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")"
                + (face == null ? "" : " face=" + face.getName());
        }

        boolean sameTarget(Target other) {
            return other != null && (entity == null ? other.entity == null && pos.equals(other.pos) && block == other.block
                : entity.equals(other.entity));
        }

        boolean tree() { return block != null && block.is(BlockTags.LOGS); }
    }

    /// Контекст взгляда, доступный при разговоре с жителем.
    /// @param armor Суммарные очки брони игрока.
    /// @param target Сохранённая цель взгляда.
    /// @param focusedMillis Длительность фокусировки в миллисекундах.
    public record Context(int armor, Target target, long focusedMillis) {
        String describe() {
            return "armor_points=" + armor + " | gaze=" + (target == null ? "none"
                : target.describe() + " | gaze_ms=" + focusedMillis);
        }
    }

    private record Focus(Target target, long lastSeen, long focusedMillis) {}

    private final ArrayDeque<Focus> history = new ArrayDeque<>(CAPACITY);
    private ServerLevel level;
    private Target candidate;
    private long started;
    private long previousSample;

    void observe(ServerPlayer player) {
        if (level != player.level()) {
            level = player.level();
            history.clear();
            candidate = null;
        }
        long now = System.nanoTime();
        Target hit = resolve(player);
        if (hit == null || !hit.sameTarget(candidate) || now - previousSample > MAX_SAMPLE_GAP) {
            candidate = hit;
            started = now;
        }
        previousSample = now;
        if (hit == null || now - started < MIN_FOCUS) return;
        history.removeIf(focus -> hit.sameTarget(focus.target));
        if (history.size() == CAPACITY) history.removeLast();
        history.addFirst(new Focus(hit, now, Duration.ofNanos(now - started).toMillis()));
    }

    Context context(ServerPlayer player, UUID resident) {
        long now = System.nanoTime();
        if (level == player.level()) {
            for (var focus : history) {
                if (now - focus.lastSeen > MAX_AGE) break;
                if (!Objects.equals(resident, focus.target.entity())) {
                    return new Context(player.getArmorValue(), focus.target, focus.focusedMillis);
                }
            }
        }
        return new Context(player.getArmorValue(), null, 0);
    }

    private static Target resolve(ServerPlayer player) {
        var hit = ResidentVoiceTarget.hit(player);
        if (hit instanceof EntityHitResult entityHit) {
            var entity = entityHit.getEntity();
            if (entity instanceof ItemEntity item)
                return new Target(item.blockPosition(), null, item.getUUID(), "item", BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString(), null);
            return new Target(entity.blockPosition(), null, entity.getUUID(), "entity", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), null);
        }
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            var pos = blockHit.getBlockPos().immutable();
            if (!player.level().isLoaded(pos)) return null;
            var block = player.level().getBlockState(pos);
            if (!block.isAir()) return new Target(pos, block, null, block.is(BlockTags.LOGS) ? "log" : "block",
                BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString(), blockHit.getDirection());
        }
        return null;
    }
}
