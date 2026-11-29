package pl.trening.domain.training.model;

/**
 * Opis jednej serii w progresji: powtórzenia lub czas, ciężar w kg lub % maksa treningowego, RIR.
 * Najwyżej jedno z {@code weightKg} i {@code percent}.
 */
public record SetSpec(Integer reps, Integer durationSec, Double weightKg, Double percent, Integer rir, boolean amrap) {

    public static SetSpec reps(int reps, double weightKg, Integer rir) {
        return new SetSpec(reps, null, weightKg, null, rir, false);
    }

    public static SetSpec percent(int reps, double percent, boolean amrap) {
        return new SetSpec(reps, null, null, percent, null, amrap);
    }

    public SetSpec withWeightKg(Double kg) {
        return new SetSpec(reps, durationSec, kg, null, rir, amrap);
    }
}
