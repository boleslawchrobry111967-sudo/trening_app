package pl.trening.feature.training.ui.plan;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.usecase.PlanService;

/** Wprowadzenie po wyborze planu (FR-006e): maksy głównych bojów i data startu. */
@HiltViewModel
public final class ActivatePlanViewModel extends ViewModel {

    public record State(PlanTemplate template, List<PlanService.MainLift> lifts, boolean replacesActive) {}

    private final PlanService plans;
    private final Clock clock;
    private final AppExecutors executors;
    private final TransactionRunner tx;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> done = new MutableLiveData<>(false);
    private final MutableLiveData<LocalDate> startDate = new MutableLiveData<>();

    @Inject
    ActivatePlanViewModel(PlanService plans, Clock clock, AppExecutors executors, TransactionRunner tx) {
        this.plans = plans;
        this.clock = clock;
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
            state.postValue(new State(t, plans.mainLifts(templateId), plans.activePlan().isPresent()));
        });
    }

    public void start(Map<String, Double> maxes) {
        State s = state.getValue();
        LocalDate date = startDate.getValue();
        if (s == null || date == null) {
            return;
        }
        executors.io().execute(() -> {
            try {
                tx.inTransaction(() -> plans.activate(s.template().id(), date, maxes));
                done.postValue(true);
            } catch (ValidationException e) {
                error.postValue(String.join("\n", e.errors()));
            }
        });
    }
}
