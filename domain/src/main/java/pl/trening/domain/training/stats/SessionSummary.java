package pl.trening.domain.training.stats;

import java.util.List;

/** Podsumowanie po treningu (FR-010). */
public record SessionSummary(long durationMillis, double volumeKg, int setCount, List<PersonalRecord> newRecords) {
    public SessionSummary {
        newRecords = List.copyOf(newRecords);
    }
}
