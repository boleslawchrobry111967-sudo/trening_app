package pl.trening.domain.training.model;

/** Ćwiczenie w treningu z biblioteki (data-model.md: WorkoutExercise). */
public record WorkoutExercise(String id, String exerciseId, int position, int restSec, Progression progression) {
}
