package dev.livingvillages.resident.action;

import dev.livingvillages.resident.WorkDisplay;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.neoforge.attachment.AttachmentType;

/// Передаёт клиенту начало жеста. Поворот головы вычисляется при отрисовке.
public final class ResidentGestures {
    enum Gesture {
        /// Утвердительный кивок.
        AGREE,
        /// Отрицательное движение головой.
        DISAGREE
    }

    /// Углы поворота головы жителя при выполнении жеста.
    /// @param pitch Вертикальный наклон головы в градусах.
    /// @param yaw Горизонтальный поворот головы в градусах.
    public record Angles(float pitch, float yaw) {}

    /// Длительность показа жеста в игровых тактах.
    public static final int DURATION = 24;
    private static final Angles STILL = new Angles(0, 0);
    private static final java.util.function.Supplier<AttachmentType<CompoundTag>> GESTURE =
        WorkDisplay.registerView("gesture", () -> AttachmentType.builder(() -> new CompoundTag())
            .sync(ByteBufCodecs.COMPOUND_TAG).build());

    /// Загружает тип синхронизируемых данных жестов.
    public static void init() {}

    static void cancel(Villager worker) { worker.removeData(GESTURE); }

    static boolean start(Villager worker, ServerLevel level, Gesture gesture) {
        if (worker.isSleeping()) return false;
        var state = new CompoundTag();
        state.putLong("started", level.getGameTime());
        state.putBoolean("agree", gesture == Gesture.AGREE);
        worker.setData(GESTURE, state);
        worker.playSound(gesture == Gesture.AGREE ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, 1, 1);
        return true;
    }

    /// Вычисляет углы движения головы для текущего кадра жеста.
    /// @param worker Житель, выполняющий действие.
    /// @param partialTick Доля игрового такта для интерполяции.
    /// @return Углы наклона и поворота.
    public static Angles angles(Villager worker, float partialTick) {
        var state = worker.getExistingDataOrNull(GESTURE);
        if (state == null || !state.contains("started") || worker.isSleeping()) return STILL;
        float progress = (worker.level().getGameTime() - state.getLongOr("started", 0) + partialTick) / DURATION;
        if (progress < 0 || progress >= 1) return STILL;
        double phase = Math.PI * 2 * progress;
        if (state.getBooleanOr("agree", false)) {
            double nod = Math.sin(phase);
            return new Angles((float)(20 * nod * nod), 0);
        }
        return new Angles(0, (float)(25 * Math.sin(2 * phase)));
    }
}
