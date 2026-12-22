package dev.livingvillages;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** Хранит отношение одной деревни к игрокам по их UUID. */
final class VillageReputation {
    static final int MIN = -1_000_000_000;
    static final int MAX = 1_000_000_000;
    private static final String KEY = "playerReputation";

    private VillageReputation() {}

    enum Rank {
        VILLAIN("Villain", "Злодей"),
        SWORN_ENEMY("Sworn enemy", "Заклятый враг"),
        ENEMY("Enemy", "Враг"),
        TROUBLEMAKER("Troublemaker", "Нарушитель"),
        SHADY_CHARACTER("Shady character", "Скользкий тип"),
        NEUTRAL("Neutral", "Нейтральный"),
        FRIENDLY("Friendly", "Дружелюбный"),
        GOOD_GUY("Good guy", "Хороший парень"),
        FRIEND("Friend", "Друг"),
        BEST_FRIEND("Best friend", "Лучший друг"),
        VIRTUOUS("Virtuous", "Добродетель");

        private static final Rank[] SCALE = values();
        final String english;
        final String russian;

        Rank(String english, String russian) {
            this.english = english;
            this.russian = russian;
        }

        static Rank of(int value) {
            int steps = (Math.abs(value) + 100_000_000) / 200_000_000;
            return SCALE[NEUTRAL.ordinal() + Integer.signum(value) * steps];
        }
    }

    record Rating(int score) {
        Rating { score = Math.clamp(score, MIN, MAX); }
        Rank rank() { return Rank.of(score); }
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
