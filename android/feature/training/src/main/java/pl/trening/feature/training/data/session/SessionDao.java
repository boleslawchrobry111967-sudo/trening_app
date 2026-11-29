package pl.trening.feature.training.data.session;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

@Dao
public interface SessionDao {
    @Query("SELECT * FROM workout_session WHERE id = :id")
    WorkoutSessionEntity findSession(String id);

    @Query("SELECT * FROM workout_session WHERE endedAt IS NULL AND deleted = 0 ORDER BY startedAt DESC LIMIT 1")
    WorkoutSessionEntity findInProgress();

    @Upsert
    void upsertSession(WorkoutSessionEntity session);

    @Query("SELECT * FROM workout_set WHERE sessionId = :sessionId AND deleted = 0 ORDER BY exerciseOrder, setNumber")
    List<WorkoutSetEntity> findSets(String sessionId);

    @Upsert
    void upsertSet(WorkoutSetEntity set);

    /** Podpowiedź serii (data-model.md: Wartości wyliczane): ta sama seria z ostatniej zakończonej sesji. */
    @Query("SELECT ws.* FROM workout_set ws JOIN workout_session s ON s.id = ws.sessionId "
            + "WHERE ws.exerciseId = :exerciseId AND ws.setNumber = :setNumber AND ws.deleted = 0 "
            + "AND s.deleted = 0 AND s.endedAt IS NOT NULL ORDER BY s.endedAt DESC LIMIT 1")
    WorkoutSetEntity findLastFinishedSet(String exerciseId, int setNumber);

    @Query("SELECT ws.* FROM workout_set ws JOIN workout_session s ON s.id = ws.sessionId "
            + "WHERE ws.exerciseId = :exerciseId AND ws.deleted = 0 AND s.deleted = 0 AND s.endedAt IS NOT NULL "
            + "ORDER BY ws.completedAt")
    List<WorkoutSetEntity> findFinishedSetsForExercise(String exerciseId);
}
