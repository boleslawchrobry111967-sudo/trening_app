package pl.trening.feature.training.ui.calendar;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.domain.training.usecase.SessionService;

/** Szczegóły dnia: zaplanowane serie z ręczną poprawką i przeniesienie treningu (T050, FR-006a, FR-006c). */
@HiltViewModel
public final class ScheduledWorkoutViewModel extends ViewModel {

    public record ExerciseSets(Exercise exercise, List<PlannedSet> sets) {}

    public record State(ScheduledWorkout scheduled, String workoutName, List<ExerciseSets> exercises,
                        boolean canStart, String error) {}

    private final PlanService plans;
    private final SessionService sessions;
    private final AppExecutors executors;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private String id;

    @Inject
    ScheduledWorkoutViewModel(PlanService plans, SessionService sessions, AppExecutors executors) {
        this.plans = plans;
        this.sessions = sessions;
        this.executors = executors;
    }

    public LiveData<State> state() {
        return state;
    }

    public void load(String scheduledId) {
        id = scheduledId;
        executors.io().execute(() -> state.postValue(build(null)));
    }

    public void move(LocalDate date) {
        run(() -> plans.moveWorkout(id, date));
    }

    public void editSet(String plannedSetId, Integer reps, Double weightKg, Integer rir) {
        run(() -> plans.editPlannedSet(plannedSetId, reps, weightKg, rir));
    }

    private void run(Runnable action) {
        executors.io().execute(() -> {
            String error = null;
            try {
                action.run();
            } catch (ValidationException e) {
                error = String.join("\n", e.errors());
            }
            state.postValue(build(error));
        });
    }

    private State build(String error) {
        ScheduledWorkout s = plans.scheduled(id).orElse(null);
        if (s == null) {
            return new State(null, "?", List.of(), false, "Nie ma takiego treningu w kalendarzu");
        }
        String name = plans.findWorkout(s.workoutId()).map(Workout::name).orElse("?");
        Map<Integer, List<PlannedSet>> byOrder = new LinkedHashMap<>();
        for (PlannedSet p : plans.plannedSets(s.id())) {
            byOrder.computeIfAbsent(p.exerciseOrder(), k -> new ArrayList<>()).add(p);
        }
        List<ExerciseSets> exercises = new ArrayList<>();
        byOrder.values().forEach(sets -> plans.exercise(sets.get(0).exerciseId())
                .ifPresent(ex -> exercises.add(new ExerciseSets(ex, sets))));
        boolean canStart = s.isPlanned() && sessions.current().isEmpty();
        return new State(s, name, exercises, canStart, error);
    }
}
