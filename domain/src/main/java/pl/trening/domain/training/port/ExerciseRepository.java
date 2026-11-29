package pl.trening.domain.training.port;

import java.util.List;
import java.util.Optional;
import pl.trening.domain.training.model.Exercise;

/** Port: biblioteka ćwiczeń. Implementacje: Room (Android), JPA (serwer), pamięć (testy). */
public interface ExerciseRepository {
    Optional<Exercise> findById(String id);

    /** Szuka nieusuniętego ćwiczenia po kluczu wbudowanym albo po nazwie (bez wielkości liter). */
    Optional<Exercise> findByKeyOrName(String keyOrName);

    List<Exercise> findAll();

    void save(Exercise exercise);
}
