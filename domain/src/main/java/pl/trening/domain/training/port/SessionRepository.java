package pl.trening.domain.training.port;

import java.util.List;
import java.util.Optional;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;

/** Port: sesje treningowe i wykonane serie. */
public interface SessionRepository {
    Optional<WorkoutSession> findSession(String id);

    Optional<WorkoutSession> findInProgress();

    void saveSession(WorkoutSession session);

    /** Nieusunięte serie sesji posortowane po kolejności ćwiczenia i numerze serii. */
    List<WorkoutSet> findSets(String sessionId);

    void saveSet(WorkoutSet set);

    /** Seria o danym numerze z ostatniej zakończonej sesji z tym ćwiczeniem (podpowiedź). */
    Optional<WorkoutSet> findLastFinishedSet(String exerciseId, int setNumber);

    /** Wszystkie serie ćwiczenia z zakończonych sesji (statystyki, rekordy). */
    List<WorkoutSet> findFinishedSetsForExercise(String exerciseId);
}
