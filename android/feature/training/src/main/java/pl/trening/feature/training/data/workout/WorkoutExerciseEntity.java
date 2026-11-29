package pl.trening.feature.training.data.workout;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import pl.trening.domain.training.model.ProgressionType;

/** Ćwiczenie w treningu (data-model.md: WorkoutExercise). Progresja zapisana jako JSON. */
@Entity(tableName = "workout_exercise", indices = @Index({"workoutId", "position"}))
public class WorkoutExerciseEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String workoutId = "";
    @NonNull public String exerciseId = "";
    public int position;
    public int restSec;
    @NonNull public ProgressionType progressionType = ProgressionType.TABLE;
    @NonNull public String progression = "{}";
    public long updatedAt;
    public boolean deleted;
}
