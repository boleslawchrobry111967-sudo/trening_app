package pl.trening.feature.training.data.schedule;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

@Dao
public interface ScheduleDao {
    @Query("SELECT * FROM scheduled_workout WHERE activePlanId = :activePlanId AND deleted = 0 ORDER BY sequence")
    List<ScheduledWorkoutEntity> findByActivePlan(String activePlanId);

    @Query("SELECT * FROM scheduled_workout WHERE id = :id")
    ScheduledWorkoutEntity findScheduled(String id);

    @Upsert
    void upsertScheduled(List<ScheduledWorkoutEntity> workouts);

    @Query("SELECT * FROM planned_set WHERE scheduledWorkoutId = :scheduledWorkoutId AND deleted = 0 "
            + "ORDER BY exerciseOrder, setNumber")
    List<PlannedSetEntity> findPlannedSets(String scheduledWorkoutId);

    @Query("SELECT * FROM planned_set WHERE id = :id")
    PlannedSetEntity findPlannedSet(String id);

    @Upsert
    void upsertPlannedSets(List<PlannedSetEntity> sets);
}
