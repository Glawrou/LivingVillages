package dev.livingvillages;

import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;

/** Передаёт фазы взмаха и еды в клиентскую модель лесоруба.
 * @param swing доля завершённого взмаха от 0 до 1
 * @param eating поднята ли рука ко рту
 */
public record ArmPose(float swing, boolean eating) {
    /** Ключ позы в состоянии отрисовки жителя. */
    public static final ContextKey<ArmPose> KEY = new ContextKey<>(Identifier.parse("livingvillages:arms"));
}
