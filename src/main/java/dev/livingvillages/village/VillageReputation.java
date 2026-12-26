package dev.livingvillages.village;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/// Хранит отношение одной деревни к игрокам по их UUID.
public final class VillageReputation {
    static final int MIN = -1_000_000_000;
    /// Наибольшая оценка отношения деревни к игроку.
    public static final int MAX = 1_000_000_000;
    private static final String KEY = "playerReputation";

    private VillageReputation() {}

    /// Именованный диапазон отношения деревни к игроку.
    public enum Rank {
        /// Злодей, нижний диапазон репутации.
        VILLAIN("Villain", "Злодей"),
        /// Заклятый враг.
        SWORN_ENEMY("Sworn enemy", "Заклятый враг"),
        /// Враг.
        ENEMY("Enemy", "Враг"),
        /// Нарушитель.
        TROUBLEMAKER("Troublemaker", "Нарушитель"),
        /// Скользкий тип.
        SHADY_CHARACTER("Shady character", "Скользкий тип"),
        /// Нейтральное отношение.
        NEUTRAL("Neutral", "Нейтральный"),
        /// Дружелюбное отношение.
        FRIENDLY("Friendly", "Дружелюбный"),
        /// Хороший знакомый.
        GOOD_GUY("Good guy", "Хороший парень"),
        /// Друг.
        FRIEND("Friend", "Друг"),
        /// Лучший друг.
        BEST_FRIEND("Best friend", "Лучший друг"),
        /// Добродетель, верхний диапазон репутации.
        VIRTUOUS("Virtuous", "Добродетель");

        private static final Rank[] SCALE = values();
        private final String english;
        private final String russian;

        Rank(String english, String russian) {
            this.english = english;
            this.russian = russian;
        }

        /// Выбирает название ранга для отображения.
        /// @param russian true для русского названия, false для английского.
        /// @return Локализованное название ранга.
        public String displayName(boolean russian) {
            return russian ? this.russian : english;
        }

        static Rank of(int value) {
            int steps = (Math.abs(value) + 100_000_000) / 200_000_000;
            return SCALE[NEUTRAL.ordinal() + Integer.signum(value) * steps];
        }
    }

    /// Оценка отношения деревни к игроку в допустимых границах.
    /// @param score Число очков отношения деревни к игроку.
    public record Rating(int score) {
        /// Создаёт оценку репутации и ограничивает её допустимым диапазоном.
        /// @param score Исходное число очков репутации.
        public Rating { score = Math.clamp(score, MIN, MAX); }
        /// Выбирает именованный ранг по величине оценки.
        /// @return Ранг отношения деревни к игроку.
        public Rank rank() { return Rank.of(score); }
    }

    static Rating read(CompoundTag village, UUID player) {
        return new Rating(village.getCompoundOrEmpty(KEY).getIntOr(player.toString(), MAX));
    }

    static boolean write(CompoundTag village, UUID player, Rating rating) {
        if (read(village, player).equals(rating)) return false;
        var entries = village.getCompoundOrEmpty(KEY);
        if (rating.score() == MAX) entries.remove(player.toString());
        else entries.putInt(player.toString(), rating.score());
        if (entries.isEmpty()) village.remove(KEY);
        else village.put(KEY, entries);
        return true;
    }
}
