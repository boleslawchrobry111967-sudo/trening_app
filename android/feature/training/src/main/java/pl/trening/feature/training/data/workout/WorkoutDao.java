package pl.trening.feature.training.data.workout;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

@Dao
public interface WorkoutDao {
    @Query("SELECT * FROM workout WHERE id = :id")
    WorkoutEntity findById(String id);

    @Query("SELECT * FROM workout WHERE deleted = 0 ORDER BY name")
    List<WorkoutEntity> findAll();

    @Query("SELECT * FROM workout_exercise WHERE workoutId = :workoutId AND deleted = 0 ORDER BY position")
    List<WorkoutExerciseEntity> findExercises(String workoutId);

    @Query("SELECT * FROM workout_exercise WHERE workoutId = :workoutId")
    List<WorkoutExerciseEntity> findAllExerciseRows(String workoutId);

    @Upsert
    void upsert(WorkoutEntity workout);

    @Upsert
    void upsertExercises(List<WorkoutExerciseEntity> exercises);
}
