package pl.trening.feature.training.data.exercise;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import pl.trening.domain.training.model.Equipment;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.ExerciseType;
import pl.trening.domain.training.model.MuscleGroup;

/** Tabela ćwiczeń (data-model.md: Exercise). */
@Entity(tableName = "exercise")
public class ExerciseEntity {
    @PrimaryKey @NonNull public String id = "";
    /** Klucz ćwiczenia wbudowanego, np. "bench-press" (kolumna nie nazywa się „key”, bo to słowo SQL). */
    @ColumnInfo(name = "builtin_key") public String builtInKey;
    @NonNull public String name = "";
    @NonNull public MuscleGroup muscleGroup = MuscleGroup.FULL_BODY;
    @NonNull public Equipment equipment = Equipment.OTHER;
    @NonNull public ExerciseType type = ExerciseType.WEIGHT;
    public boolean custom;
    public long updatedAt;
    public boolean deleted;

    public static ExerciseEntity from(Exercise x) {
        ExerciseEntity e = new ExerciseEntity();
        e.id = x.id();
        e.builtInKey = x.key();
        e.name = x.name();
        e.muscleGroup = x.muscleGroup();
        e.equipment = x.equipment();
        e.type = x.type();
        e.custom = x.custom();
        e.updatedAt = x.updatedAt();
        e.deleted = x.deleted();
        return e;
    }

    public Exercise toDomain() {
        return new Exercise(id, builtInKey, name, muscleGroup, equipment, type, custom, updatedAt, deleted);
    }
}
