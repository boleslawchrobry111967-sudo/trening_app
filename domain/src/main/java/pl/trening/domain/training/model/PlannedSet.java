package pl.trening.domain.training.model;

/** Zaplanowana seria konkretnej sesji (data-model.md: PlannedSet). */
public record PlannedSet(
        String id,
        String scheduledWorkoutId,
        String exerciseId,
        int exerciseOrder,
        int setNumber,
        Integer reps,
        Integer durationSec,
        Double weightKg,
        Integer rir,
        boolean amrap,
        boolean manuallyEdited,
        long updatedAt,
        boolean deleted) {

    public PlannedSet edited(Integer newReps, Double newWeightKg, Integer newRir, long now) {
        return new PlannedSet(id, scheduledWorkoutId, exerciseId, exerciseOrder, setNumber, newReps, durationSec,
                newWeightKg, newRir, amrap, true, now, deleted);
    }
}
