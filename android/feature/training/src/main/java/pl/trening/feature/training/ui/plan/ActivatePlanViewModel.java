package pl.trening.feature.training.ui.plan;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.usecase.PlanDraft;
import pl.trening.domain.training.usecase.PlanService;

/**
 * Wprowadzenie po wyborze planu: krok 1 to data startu i maksy głównych bojów (FR-006e),
 * krok 2 to przegląd ćwiczeń z zamianą, usuwaniem i zmianą serii (FR-006g).
 */
@HiltViewModel
public final class ActivatePlanViewModel extends ViewModel {

    public record State(PlanTemplate template, PlanDraft draft, List<PlanService.MainLift> lifts,
                        List<Exercise> library, boolean replacesActive, int step, int version) {
        State with(List<PlanService.MainLift> newLifts, int newStep) {
            return new State(template, draft, newLifts, library, replacesActive, newStep, version + 1);
        }
    }

    private final PlanService plans;
    private final AppExecutors executors;
    private final TransactionRunner tx;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> done = new MutableLiveData<>(false);
    private final MutableLiveData<LocalDate> startDate = new MutableLiveData<>();
    /** Maksy wpisane przez użytkownika, po id ćwiczenia; przechodzą na ćwiczenie po zamianie. */
    private final Map<String, Double> maxes = new HashMap<>();

    @Inject
    ActivatePlanViewModel(PlanService plans, Clock clock, AppExecutors executors, TransactionRunner tx) {
        this.plans = plans;
        this.executors = executors;
        this.tx = tx;
        startDate.setValue(clock.today());
    }

    public LiveData<State> state() { return state; }

    public LiveData<String> error() { return error; }

    public LiveData<Boolean> done() { return done; }

    public LiveData<LocalDate> startDate() { return startDate; }

    public void setStartDate(LocalDate date) {
        startDate.setValue(date);
    }

    /** Wpisana wartość maksa albo podpowiedź z bazy/szablonu. */
    public Double maxFor(PlanService.MainLift lift) {
        return maxes.containsKey(lift.exerciseId()) ? maxes.get(lift.exerciseId()) : lift.trainingMaxKg();
    }

    public void load(String templateId) {
        if (state.getValue() != null) {
            return;
        }
        executors.io().execute(() -> {
            PlanTemplate t = plans.findTemplate(templateId).orElse(null);
            if (t == null) {
                error.postValue("Nie ma takiego planu");
                return;
            }
            PlanDraft draft = plans.draft(templateId);
            state.postValue(new State(t, draft, plans.mainLifts(draft), plans.exerciseLibrary(),
                    plans.activePlan().isPresent(), 1, 0));
        });
    }

    /** Krok 1 → 2: zapamiętuje maksy i sprawdza, czy są wszystkie. */
    public void next(Map<String, Double> typed) {
        State s = state.getValue();
        if (s == null) {
            return;
        }
        rememberMaxes(s, typed);
        StringBuilder missing = new StringBuilder();
        for (PlanService.MainLift lift : s.lifts()) {
            Double kg = maxes.get(lift.exerciseId());
            if (kg == null || kg <= 0) {
                missing.append(missing.length() == 0 ? "" : "\n").append("Podaj maks dla: ").append(lift.name());
            }
        }
        if (missing.length() > 0) {
            error.setValue(missing.toString());
            return;
        }
        error.setValue(null);
        state.setValue(s.with(s.lifts(), 2));
    }

    public void back() {
        State s = state.getValue();
        if (s != null) {
            error.setValue(null);
            refresh(s, 1);
        }
    }

    public void replace(int workout, int exercise, Exercise replacement) {
        State s = state.getValue();
        if (s == null) {
            return;
        }
        String previous = s.draft().replaceExercise(workout, exercise, replacement);
        if (maxes.containsKey(previous) && !maxes.containsKey(replacement.id())) {
            maxes.put(replacement.id(), maxes.get(previous));
        }
        refresh(s, s.step());
    }

    public void remove(int workout, int exercise) {
        State s = state.getValue();
        if (s == null) {
            return;
        }
        try {
            s.draft().removeExercise(workout, exercise);
            error.setValue(null);
        } catch (ValidationException e) {
            error.setValue(String.join("\n", e.errors()));
        }
        refresh(s, s.step());
    }

    /** Zwraca komunikat błędu albo null, gdy serie zapisano. */
    public String setSessions(int workout, int exercise, List<String> lines) {
        State s = state.getValue();
        if (s == null) {
            return null;
        }
        try {
            s.draft().setSessions(workout, exercise, lines);
        } catch (ValidationException e) {
            return String.join("\n", e.errors());
        }
        refresh(s, s.step());
        return null;
    }

    public void start() {
        State s = state.getValue();
        LocalDate date = startDate.getValue();
        if (s == null || date == null) {
            return;
        }
        Map<String, Double> snapshot = new HashMap<>(maxes);
        executors.io().execute(() -> {
            try {
                tx.inTransaction(() -> plans.activate(s.draft(), date, snapshot));
                done.postValue(true);
            } catch (ValidationException e) {
                error.postValue(String.join("\n", e.errors()));
                // Brakuje maksa (np. seria zmieniona na % maksa): wróć do kroku z maksami.
                List<PlanService.MainLift> lifts = plans.mainLifts(s.draft());
                boolean missing = lifts.stream().anyMatch(l -> snapshot.get(l.exerciseId()) == null);
                state.postValue(s.with(lifts, missing ? 1 : s.step()));
            }
        });
    }

    private void rememberMaxes(State s, Map<String, Double> typed) {
        for (PlanService.MainLift lift : s.lifts()) {
            Double kg = typed.get(lift.exerciseId());
            if (kg != null) {
                maxes.put(lift.exerciseId(), kg);
            } else {
                maxes.remove(lift.exerciseId());
            }
        }
    }

    private void refresh(State s, int step) {
        executors.io().execute(() -> state.postValue(s.with(plans.mainLifts(s.draft()), step)));
    }
}
