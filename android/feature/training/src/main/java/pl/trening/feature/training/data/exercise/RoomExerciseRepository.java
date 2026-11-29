package pl.trening.feature.training.data.exercise;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.inject.Inject;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.port.ExerciseRepository;

/** Adapter Room portu {@link ExerciseRepository}. Wywoływać poza wątkiem UI. */
public final class RoomExerciseRepository implements ExerciseRepository {
    private final ExerciseDao dao;

    @Inject
    public RoomExerciseRepository(ExerciseDao dao) {
        this.dao = dao;
    }

    @Override public Optional<Exercise> findById(String id) {
        ExerciseEntity e = dao.findById(id);
        return e == null ? Optional.empty() : Optional.of(e.toDomain());
    }

    @Override public Optional<Exercise> findByKeyOrName(String keyOrName) {
        String k = keyOrName.toLowerCase(Locale.ROOT);
        ExerciseEntity byKey = dao.findByKey(k);
        if (byKey != null) {
            return Optional.of(byKey.toDomain());
        }
        // Porównanie nazw w Javie: LOWER() w SQLite nie zna polskich liter
        return dao.findAll().stream().filter(e -> e.name.toLowerCase(Locale.ROOT).equals(k))
                .findFirst().map(ExerciseEntity::toDomain);
    }

    @Override public List<Exercise> findAll() {
        return dao.findAll().stream().map(ExerciseEntity::toDomain).collect(Collectors.toList());
    }

    @Override public void save(Exercise exercise) {
        dao.upsert(ExerciseEntity.from(exercise));
    }
}
