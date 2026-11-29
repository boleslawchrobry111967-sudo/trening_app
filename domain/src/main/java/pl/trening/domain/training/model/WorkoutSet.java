package pl.trening.domain.training.model;

/** Wykonana seria z faktycznymi wartościami (data-model.md: WorkoutSet). */
public record WorkoutSet(
        String id,
        String sessionId,
        String exerciseId,
        int exerciseOrder,
        int setNumber,
        Integer reps,
        Double weightKg,
        Integer durationSec,
        Integer rir,
        String note,
        long completedAt,
        String plannedSetId,
        long updatedAt,
        boolean deleted) {
}
