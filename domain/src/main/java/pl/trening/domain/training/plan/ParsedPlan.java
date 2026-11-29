package pl.trening.domain.training.plan;

import java.util.List;
import java.util.Map;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.Workout;

/**
 * Wynik wczytania szablonu JSON.
 *
 * @param newExercises   ćwiczenia, których nie było w bibliotece (dodawane jako własne)
 * @param trainingMaxes  maksy treningowe z pliku: id ćwiczenia → kg
 */
public record ParsedPlan(PlanTemplate template, List<Workout> workouts, List<Exercise> newExercises,
                         Map<String, Double> trainingMaxes) {
}
