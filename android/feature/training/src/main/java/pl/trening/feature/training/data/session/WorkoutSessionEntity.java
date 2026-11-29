package pl.trening.feature.training.data.session;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import pl.trening.domain.training.model.WorkoutSession;

/** Sesja treningowa (data-model.md: WorkoutSession). {@code endedAt == null} = w trakcie. */
@Entity(tableName = "workout_session", indices = @Index("startedAt"))
public class WorkoutSessionEntity {
    @PrimaryKey @NonNull public String id = "";
    public long startedAt;
    public Long endedAt;
    public String scheduledWorkoutId;
    public String note;
    public long updatedAt;
    public boolean deleted;

    public static WorkoutSessionEntity from(WorkoutSession s) {
        WorkoutSessionEntity e = new WorkoutSessionEntity();
        e.id = s.id();
        e.startedAt = s.startedAt();
        e.endedAt = s.endedAt();
        e.scheduledWorkoutId = s.scheduledWorkoutId();
        e.note = s.note();
        e.updatedAt = s.updatedAt();
        e.deleted = s.deleted();
        return e;
    }

    public WorkoutSession toDomain() {
        return new WorkoutSession(id, startedAt, endedAt, scheduledWorkoutId, note, updatedAt, deleted);
    }
}
