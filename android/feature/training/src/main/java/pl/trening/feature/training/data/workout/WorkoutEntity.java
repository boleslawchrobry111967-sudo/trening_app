package pl.trening.feature.training.data.workout;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Tabela treningów w bibliotece (data-model.md: Workout). */
@Entity(tableName = "workout")
public class WorkoutEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String name = "";
    public String description;
    public long updatedAt;
    public boolean deleted;
}
