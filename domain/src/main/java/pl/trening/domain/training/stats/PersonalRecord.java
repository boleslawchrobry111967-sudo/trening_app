package pl.trening.domain.training.stats;

/** Rekord osobisty w jednej kategorii dla ćwiczenia. */
public record PersonalRecord(String exerciseId, Kind kind, double value, String setId) {
    public enum Kind { MAX_WEIGHT, MAX_ONE_REP_MAX, MAX_SET_VOLUME, MAX_DURATION }
}
