package pl.trening.feature.training.data.exercise;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

@Dao
public interface ExerciseDao {
    @Query("SELECT * FROM exercise WHERE id = :id")
    ExerciseEntity findById(String id);

    @Query("SELECT * FROM exercise WHERE deleted = 0 AND builtin_key = :key LIMIT 1")
    ExerciseEntity findByKey(String key);

    @Query("SELECT * FROM exercise WHERE deleted = 0 ORDER BY name")
    List<ExerciseEntity> findAll();

    @Query("SELECT COUNT(*) FROM exercise")
    int count();

    @Upsert
    void upsert(ExerciseEntity exercise);

    @Upsert
    void upsertAll(List<ExerciseEntity> exercises);
}
