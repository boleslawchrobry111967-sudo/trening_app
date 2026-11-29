package pl.trening.domain.training.port;

import java.util.List;
import java.util.Optional;
import pl.trening.domain.training.model.Workout;

/** Port: biblioteka treningów. */
public interface WorkoutRepository {
    Optional<Workout> findById(String id);

    List<Workout> findAll();

    void save(Workout workout);
}
