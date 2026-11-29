package pl.trening.feature.training.data.schedule;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import pl.trening.domain.training.model.PlannedSet;

/** Zaplanowana seria (data-model.md: PlannedSet). */
@Entity(tableName = "planned_set", indices = @Index("scheduledWorkoutId"))
public class PlannedSetEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String scheduledWorkoutId = "";
    @NonNull public String exerciseId = "";
    public int exerciseOrder;
    public int setNumber;
    public Integer reps;
    public Integer durationSec;
    public Double weightKg;
    public Integer rir;
    public boolean amrap;
    public boolean manuallyEdited;
    public long updatedAt;
    public boolean deleted;

    public static PlannedSetEntity from(PlannedSet s) {
        PlannedSetEntity e = new PlannedSetEntity();
        e.id = s.id();
        e.scheduledWorkoutId = s.scheduledWorkoutId();
        e.exerciseId = s.exerciseId();
        e.exerciseOrder = s.exerciseOrder();
        e.setNumber = s.setNumber();
        e.reps = s.reps();
        e.durationSec = s.durationSec();
        e.weightKg = s.weightKg();
        e.rir = s.rir();
        e.amrap = s.amrap();
        e.manuallyEdited = s.manuallyEdited();
        e.updatedAt = s.updatedAt();
        e.deleted = s.deleted();
        return e;
    }

    public PlannedSet toDomain() {
        return new PlannedSet(id, scheduledWorkoutId, exerciseId, exerciseOrder, setNumber, reps, durationSec,
                weightKg, rir, amrap, manuallyEdited, updatedAt, deleted);
    }
}
