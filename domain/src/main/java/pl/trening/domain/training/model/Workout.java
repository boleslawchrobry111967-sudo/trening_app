package pl.trening.domain.training.model;

import java.util.List;

/** Trening w bibliotece, np. „A Push” (data-model.md: Workout). */
public record Workout(String id, String name, String description, List<WorkoutExercise> exercises,
                      long updatedAt, boolean deleted) {
    public Workout {
        exercises = List.copyOf(exercises);
    }
}
