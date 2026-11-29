package pl.trening.domain.training.port;

import java.util.List;
import java.util.Optional;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledWorkout;

/** Port: kalendarz (zaplanowane treningi) i zaplanowane serie. */
public interface ScheduleRepository {
    /** Nieusunięte treningi planu posortowane po {@code sequence}. */
    List<ScheduledWorkout> findByActivePlan(String activePlanId);

    Optional<ScheduledWorkout> findScheduled(String id);

    void saveScheduled(List<ScheduledWorkout> workouts);

    /** Serie posortowane po kolejności ćwiczenia i numerze serii. */
    List<PlannedSet> findPlannedSets(String scheduledWorkoutId);

    Optional<PlannedSet> findPlannedSet(String id);

    void savePlannedSets(List<PlannedSet> sets);
}
