package pl.trening.domain.training.model;

/** Element cyklu planu: trening albo dzień przerwy. */
public record CycleSlot(String workoutId) {
    public static final CycleSlot REST = new CycleSlot(null);

    public static CycleSlot workout(String workoutId) {
        return new CycleSlot(workoutId);
    }

    public boolean isRest() {
        return workoutId == null;
    }
}
