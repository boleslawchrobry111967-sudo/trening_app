package pl.trening.feature.training.data.workout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.inject.Inject;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.model.WorkoutExercise;
import pl.trening.domain.training.plan.ProgressionJson;
import pl.trening.domain.training.port.WorkoutRepository;

/** Adapter Room portu {@link WorkoutRepository}: trening z listą ćwiczeń w dwóch tabelach. */
public final class RoomWorkoutRepository implements WorkoutRepository {
    private final WorkoutDao dao;
    private final TransactionRunner tx;

    @Inject
    public RoomWorkoutRepository(WorkoutDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    @Override public Optional<Workout> findById(String id) {
        WorkoutEntity w = dao.findById(id);
        return w == null ? Optional.empty() : Optional.of(toDomain(w));
    }

    @Override public List<Workout> findAll() {
        return dao.findAll().stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override public void save(Workout workout) {
        tx.run(() -> {
            WorkoutEntity w = new WorkoutEntity();
            w.id = workout.id();
            w.name = workout.name();
            w.description = workout.description();
            w.updatedAt = workout.updatedAt();
            w.deleted = workout.deleted();
            dao.upsert(w);

            List<WorkoutExerciseEntity> rows = new ArrayList<>();
            Set<String> kept = new HashSet<>();
            for (WorkoutExercise x : workout.exercises()) {
                WorkoutExerciseEntity e = new WorkoutExerciseEntity();
                e.id = x.id();
                e.workoutId = workout.id();
                e.exerciseId = x.exerciseId();
                e.position = x.position();
                e.restSec = x.restSec();
                e.progressionType = x.progression().type();
                e.progression = ProgressionJson.encode(x.progression());
                e.updatedAt = workout.updatedAt();
                rows.add(e);
                kept.add(x.id());
            }
            // Usunięte z treningu pozycje: soft delete (constitution.md, zasada V)
            for (WorkoutExerciseEntity old : dao.findAllExerciseRows(workout.id())) {
                if (!kept.contains(old.id) && !old.deleted) {
                    old.deleted = true;
                    old.updatedAt = workout.updatedAt();
                    rows.add(old);
                }
            }
            dao.upsertExercises(rows);
        });
    }

    private Workout toDomain(WorkoutEntity w) {
        List<WorkoutExercise> exercises = dao.findExercises(w.id).stream()
                .map(e -> new WorkoutExercise(e.id, e.exerciseId, e.position, e.restSec,
                        ProgressionJson.decode(e.progression)))
                .collect(Collectors.toList());
        return new Workout(w.id, w.name, w.description, exercises, w.updatedAt, w.deleted);
    }
}
