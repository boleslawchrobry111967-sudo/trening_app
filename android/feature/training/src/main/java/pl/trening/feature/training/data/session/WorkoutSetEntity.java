package pl.trening.feature.training.data.session;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import pl.trening.domain.training.model.WorkoutSet;

/** Wykonana seria (data-model.md: WorkoutSet). */
@Entity(tableName = "workout_set",
        indices = {@Index("sessionId"), @Index({"exerciseId", "completedAt"})})
public class WorkoutSetEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String sessionId = "";
    @NonNull public String exerciseId = "";
    public int exerciseOrder;
    public int setNumber;
    public Integer reps;
    public Double weightKg;
    public Integer durationSec;
    public Integer rir;
    public String note;
    public long completedAt;
    public String plannedSetId;
    public long updatedAt;
    public boolean deleted;

    public static WorkoutSetEntity from(WorkoutSet s) {
        WorkoutSetEntity e = new WorkoutSetEntity();
        e.id = s.id();
        e.sessionId = s.sessionId();
        e.exerciseId = s.exerciseId();
        e.exerciseOrder = s.exerciseOrder();
        e.setNumber = s.setNumber();
        e.reps = s.reps();
        e.weightKg = s.weightKg();
        e.durationSec = s.durationSec();
        e.rir = s.rir();
        e.note = s.note();
        e.completedAt = s.completedAt();
        e.plannedSetId = s.plannedSetId();
        e.updatedAt = s.updatedAt();
        e.deleted = s.deleted();
        return e;
    }

    public WorkoutSet toDomain() {
        return new WorkoutSet(id, sessionId, exerciseId, exerciseOrder, setNumber, reps, weightKg, durationSec, rir,
                note, completedAt, plannedSetId, updatedAt, deleted);
    }
}
