package pl.trening.feature.training.data.schedule;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.time.LocalDate;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;

/** Trening w kalendarzu (data-model.md: ScheduledWorkout). Data jako epoch day. */
@Entity(tableName = "scheduled_workout",
        indices = {@Index({"activePlanId", "sequence"}), @Index("date")})
public class ScheduledWorkoutEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String activePlanId = "";
    @NonNull public String workoutId = "";
    public int sequence;
    public int round;
    public int sessionIndex;
    public long date;
    public int gapBeforeDays;
    @NonNull public ScheduledStatus status = ScheduledStatus.PLANNED;
    public String sessionId;
    public long updatedAt;
    public boolean deleted;

    public static ScheduledWorkoutEntity from(ScheduledWorkout s) {
        ScheduledWorkoutEntity e = new ScheduledWorkoutEntity();
        e.id = s.id();
        e.activePlanId = s.activePlanId();
        e.workoutId = s.workoutId();
        e.sequence = s.sequence();
        e.round = s.round();
        e.sessionIndex = s.sessionIndex();
        e.date = s.date().toEpochDay();
        e.gapBeforeDays = s.gapBeforeDays();
        e.status = s.status();
        e.sessionId = s.sessionId();
        e.updatedAt = s.updatedAt();
        e.deleted = s.deleted();
        return e;
    }

    public ScheduledWorkout toDomain() {
        return new ScheduledWorkout(id, activePlanId, workoutId, sequence, round, sessionIndex,
                LocalDate.ofEpochDay(date), gapBeforeDays, status, sessionId, updatedAt, deleted);
    }
}
