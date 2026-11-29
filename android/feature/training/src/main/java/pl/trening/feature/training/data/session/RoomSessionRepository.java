package pl.trening.feature.training.data.session;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.inject.Inject;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;
import pl.trening.domain.training.port.SessionRepository;

/** Adapter Room portu {@link SessionRepository}. Zapis poza wątkiem UI (T026). */
public final class RoomSessionRepository implements SessionRepository {
    private final SessionDao dao;

    @Inject
    public RoomSessionRepository(SessionDao dao) {
        this.dao = dao;
    }

    @Override public Optional<WorkoutSession> findSession(String id) {
        return Optional.ofNullable(dao.findSession(id)).map(WorkoutSessionEntity::toDomain);
    }

    @Override public Optional<WorkoutSession> findInProgress() {
        return Optional.ofNullable(dao.findInProgress()).map(WorkoutSessionEntity::toDomain);
    }

    @Override public void saveSession(WorkoutSession session) {
        dao.upsertSession(WorkoutSessionEntity.from(session));
    }

    @Override public List<WorkoutSet> findSets(String sessionId) {
        return dao.findSets(sessionId).stream().map(WorkoutSetEntity::toDomain).collect(Collectors.toList());
    }

    @Override public void saveSet(WorkoutSet set) {
        dao.upsertSet(WorkoutSetEntity.from(set));
    }

    @Override public Optional<WorkoutSet> findLastFinishedSet(String exerciseId, int setNumber) {
        return Optional.ofNullable(dao.findLastFinishedSet(exerciseId, setNumber)).map(WorkoutSetEntity::toDomain);
    }

    @Override public List<WorkoutSet> findFinishedSetsForExercise(String exerciseId) {
        return dao.findFinishedSetsForExercise(exerciseId).stream().map(WorkoutSetEntity::toDomain)
                .collect(Collectors.toList());
    }
}
