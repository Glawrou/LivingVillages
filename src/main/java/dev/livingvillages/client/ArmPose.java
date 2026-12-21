package dev.livingvillages.client;

import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;

/** Передаёт фазы взмаха и еды в клиентскую модель лесоруба.
 * @param swing доля завершённого взмаха от 0 до 1
 * @param looping непрерывное действие с поднятой рукой, включая начало цикла
 * @param eating поднята ли рука ко рту
 */
public record ArmPose(float swing, boolean eating, boolean looping) {
    /** Создаёт позу одиночного действия.
     * @param swing фаза взмаха от 0 до 1
     * @param eating поднята ли рука ко рту
     */
    public ArmPose(float swing, boolean eating) {
        this(swing, eating, false);
    }

    /** Угол движения рук при крафте в радианах от нуля до двух пи. */
    public static final ContextKey<Float> CRAFT = new ContextKey<>(Identifier.parse("livingvillages:craft"));
    /** Признак ночного сна, при котором модель закрывает глаза. */
    public static final ContextKey<Boolean> SLEEP = new ContextKey<>(Identifier.parse("livingvillages:sleep"));
    /** Ключ позы в состоянии отрисовки жителя. */
    public static final ContextKey<ArmPose> KEY = new ContextKey<>(Identifier.parse("livingvillages:arms"));
}
