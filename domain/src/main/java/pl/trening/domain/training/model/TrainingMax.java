package pl.trening.domain.training.model;

/** Maks treningowy dla progresji procentowej (data-model.md: TrainingMax). */
public record TrainingMax(String id, String exerciseId, double weightKg, long updatedAt, boolean deleted) {
}
