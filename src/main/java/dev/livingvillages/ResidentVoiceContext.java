package dev.livingvillages;

/** Данные о взгляде, экипировке и отношении деревни на момент завершения реплики. */
record ResidentVoiceContext(ResidentGaze.Context gaze, VillageReputation.Rating reputation) {
    String describe() {
        return describe(false);
    }

    String journal() {
        return describe(true);
    }

    private String describe(boolean russian) {
        String context = gaze.describe() + " | village_reputation=";
        if (reputation == null) return context + "unassigned";
        var rank = reputation.rank();
        return context + reputation.score() + " | village_rank=" + (russian ? rank.russian : rank.english);
    }

    boolean usesDefaultTrust() { return reputation == null || reputation.score() == VillageReputation.MAX; }
}
