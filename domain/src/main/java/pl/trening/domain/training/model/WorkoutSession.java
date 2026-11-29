package pl.trening.domain.training.model;

/** Sesja treningowa (data-model.md: WorkoutSession). {@code endedAt == null} = w trakcie. */
public record WorkoutSession(String id, long startedAt, Long endedAt, String scheduledWorkoutId, String note,
                             long updatedAt, boolean deleted) {

    public boolean inProgress() {
        return endedAt == null && !deleted;
    }

    public WorkoutSession finished(long at, String finalNote) {
        return new WorkoutSession(id, startedAt, at, scheduledWorkoutId, finalNote, at, deleted);
    }

    public WorkoutSession abandoned(long at) {
        return new WorkoutSession(id, startedAt, endedAt, scheduledWorkoutId, note, at, true);
    }
}
