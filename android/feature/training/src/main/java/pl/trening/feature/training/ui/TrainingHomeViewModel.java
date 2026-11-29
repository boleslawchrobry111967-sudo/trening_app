package pl.trening.feature.training.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.domain.training.usecase.SessionService;

/** Ekran startowy modułu: wybór planu albo najbliższe treningi z kalendarza. */
@HiltViewModel
public final class TrainingHomeViewModel extends ViewModel {

    /** Wiersz kalendarza, np. „pon 30.11 · A Push (A1)”. */
    public record CalendarRow(String scheduledId, LocalDate date, String workoutName, int sessionIndex, int round, boolean done) {}

    /**
     * @param sessionInProgress trwa trening (przycisk „Kontynuuj”)
     * @param todayId           zaplanowany trening na dziś lub zaległy (przycisk „Rozpocznij”), albo null
     */
    public record State(String planName, List<PlanTemplate> templates, List<CalendarRow> calendar, String error,
                        boolean sessionInProgress, String todayId, String todayName) {
        boolean hasPlan() {
            return planName != null;
        }
    }

    private static final int DAYS_SHOWN = 21;

    private final PlanService plans;
    private final SessionService sessions;
    private final Clock clock;
    private final AppExecutors executors;
    private final MutableLiveData<State> state = new MutableLiveData<>();

    @Inject
    TrainingHomeViewModel(PlanService plans, SessionService sessions, Clock clock, AppExecutors executors) {
        this.plans = plans;
        this.sessions = sessions;
        this.clock = clock;
        this.executors = executors;
        refresh();
    }

    public LiveData<State> state() {
        return state;
    }

    public void refresh() {
        executors.io().execute(() -> state.postValue(load(null)));
    }

    public void activate(String templateId) {
        executors.io().execute(() -> {
            try {
                plans.activate(templateId, clock.today());
                state.postValue(load(null));
            } catch (ValidationException e) {
                state.postValue(load(String.join("\n", e.errors())));
            }
        });
    }

    private State load(String error) {
        List<PlanTemplate> templates = plans.templates();
        boolean inProgress = sessions.current().isPresent();
        ActivePlan active = plans.activePlan().orElse(null);
        if (active == null) {
            return new State(null, templates, List.of(), error, inProgress, null, null);
        }
        String planName = plans.findTemplate(active.planTemplateId()).map(PlanTemplate::name).orElse("?");
        LocalDate today = clock.today();
        List<CalendarRow> rows = new ArrayList<>();
        for (ScheduledWorkout s : plans.calendar(today.minusDays(7), today.plusDays(DAYS_SHOWN))) {
            String name = plans.findWorkout(s.workoutId()).map(Workout::name).orElse("?");
            rows.add(new CalendarRow(s.id(), s.date(), name, s.sessionIndex(), s.round(), s.status() == ScheduledStatus.DONE));
        }
        ScheduledWorkout next = plans.nextWorkout().filter(s -> !s.date().isAfter(today)).orElse(null);
        String nextName = next == null ? null : plans.findWorkout(next.workoutId()).map(Workout::name).orElse("?");
        return new State(planName, templates, rows, error, inProgress, next == null ? null : next.id(), nextName);
    }
}
