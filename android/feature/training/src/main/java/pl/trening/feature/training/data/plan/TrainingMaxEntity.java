package pl.trening.feature.training.data.plan;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import pl.trening.domain.training.model.TrainingMax;

/** Maks treningowy (data-model.md: TrainingMax). */
@Entity(tableName = "training_max", indices = @Index("exerciseId"))
public class TrainingMaxEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String exerciseId = "";
    public double weightKg;
    public long updatedAt;
    public boolean deleted;

    public static TrainingMaxEntity from(TrainingMax m) {
        TrainingMaxEntity e = new TrainingMaxEntity();
        e.id = m.id();
        e.exerciseId = m.exerciseId();
        e.weightKg = m.weightKg();
        e.updatedAt = m.updatedAt();
        e.deleted = m.deleted();
        return e;
    }

    public TrainingMax toDomain() {
        return new TrainingMax(id, exerciseId, weightKg, updatedAt, deleted);
    }
}
