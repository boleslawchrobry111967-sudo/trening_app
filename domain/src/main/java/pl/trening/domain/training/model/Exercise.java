package pl.trening.domain.training.model;

/**
 * Ćwiczenie z biblioteki (data-model.md: Exercise).
 *
 * @param key stały klucz ćwiczenia wbudowanego (np. "bench-press"), używany w szablonach JSON; null dla własnych
 */
public record Exercise(
        String id,
        String key,
        String name,
        MuscleGroup muscleGroup,
        Equipment equipment,
        ExerciseType type,
        boolean custom,
        long updatedAt,
        boolean deleted) {
}
