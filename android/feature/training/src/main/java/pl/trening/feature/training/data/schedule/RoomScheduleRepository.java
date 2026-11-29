package pl.trening.feature.training.data.schedule;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.inject.Inject;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.port.ScheduleRepository;

/** Adapter Room portu {@link ScheduleRepository}. */
public final class RoomScheduleRepository implements ScheduleRepository {
    private final ScheduleDao dao;
    private final TransactionRunner tx;

    @Inject
    public RoomScheduleRepository(ScheduleDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    @Override public List<ScheduledWorkout> findByActivePlan(String activePlanId) {
        return dao.findByActivePlan(activePlanId).stream().map(ScheduledWorkoutEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override public Optional<ScheduledWorkout> findScheduled(String id) {
        return Optional.ofNullable(dao.findScheduled(id)).map(ScheduledWorkoutEntity::toDomain);
    }

    @Override public void saveScheduled(List<ScheduledWorkout> workouts) {
        // Przesunięcie kalendarza zapisuje się w całości albo wcale
        tx.run(() -> dao.upsertScheduled(workouts.stream().map(ScheduledWorkoutEntity::from)
                .collect(Collectors.toList())));
    }

    @Override public List<PlannedSet> findPlannedSets(String scheduledWorkoutId) {
        return dao.findPlannedSets(scheduledWorkoutId).stream().map(PlannedSetEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override public Optional<PlannedSet> findPlannedSet(String id) {
        return Optional.ofNullable(dao.findPlannedSet(id)).map(PlannedSetEntity::toDomain);
    }

    @Override public void savePlannedSets(List<PlannedSet> sets) {
        tx.run(() -> dao.upsertPlannedSets(sets.stream().map(PlannedSetEntity::from).collect(Collectors.toList())));
    }
}
