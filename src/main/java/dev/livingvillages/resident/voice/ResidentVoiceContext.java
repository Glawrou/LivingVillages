package dev.livingvillages.resident.voice;

import dev.livingvillages.village.VillageReputation;

/// Данные о взгляде, экипировке и отношении деревни на момент завершения реплики.
/// @param gaze Сохранённый контекст взгляда игрока.
/// @param reputation Отношение деревни к игроку во время запроса.
public record ResidentVoiceContext(ResidentGaze.Context gaze, VillageReputation.Rating reputation) {
    String describe() {
        return describe(false);
    }

    /// Форматирует контекст текущего взаимодействия для отладочного журнала.
    /// @return Строка контекста вызова модели.
    public String journal() {
        return describe(true);
    }

    private String describe(boolean russian) {
        String context = gaze.describe() + " | village_reputation=";
        if (reputation == null) return context + "unassigned";
        var rank = reputation.rank();
        return context + reputation.score() + " | village_rank=" + rank.displayName(russian);
    }

    boolean usesDefaultTrust() { return reputation == null || reputation.score() == VillageReputation.MAX; }
}
