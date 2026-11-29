package pl.trening.domain.training.stats;

/** Szacowany 1RM wzorem Epleya (research.md, punkt 9). */
public final class OneRepMax {
    private OneRepMax() {}

    /** @return szacowany 1RM albo null, gdy powtórzeń jest poza zakresem 1–12 lub brak ciężaru */
    public static Double epley(Double weightKg, Integer reps) {
        if (weightKg == null || reps == null || reps < 1 || reps > 12) {
            return null;
        }
        if (reps == 1) {
            return weightKg;
        }
        return weightKg * (1 + reps / 30.0);
    }
}
