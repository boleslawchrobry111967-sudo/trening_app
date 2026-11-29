package pl.trening.feature.training.ui.calendar;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.domain.common.Clock;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.usecase.PlanService;

/** Widok miesiąca z treningami zaplanowanymi i wykonanymi (T050). */
@HiltViewModel
public final class CalendarViewModel extends ViewModel {

    public record DayItem(String scheduledId, String workoutName, boolean done) {}

    /** Siatka od poniedziałku przed 1. dniem miesiąca, 6 tygodni. */
    public record Month(YearMonth month, LocalDate gridStart, LocalDate today, Map<LocalDate, List<DayItem>> items) {}

    private final PlanService plans;
    private final Clock clock;
    private final AppExecutors executors;
    private final MutableLiveData<Month> month = new MutableLiveData<>();
    private YearMonth shown;

    @Inject
    CalendarViewModel(PlanService plans, Clock clock, AppExecutors executors) {
        this.plans = plans;
        this.clock = clock;
        this.executors = executors;
        shown = YearMonth.from(clock.today());
    }

    public LiveData<Month> month() {
        return month;
    }

    public void shift(int months) {
        shown = shown.plusMonths(months);
        refresh();
    }

    public void refresh() {
        YearMonth m = shown;
        executors.io().execute(() -> {
            LocalDate start = m.atDay(1);
            while (start.getDayOfWeek() != DayOfWeek.MONDAY) {
                start = start.minusDays(1);
            }
            LocalDate end = start.plusDays(41);
            Map<LocalDate, List<DayItem>> items = new TreeMap<>();
            Map<String, String> names = new TreeMap<>();
            for (ScheduledWorkout s : plans.calendar(start, end)) {
                String name = names.computeIfAbsent(s.workoutId(),
                        id -> plans.findWorkout(id).map(Workout::name).orElse("?"));
                items.computeIfAbsent(s.date(), d -> new ArrayList<>())
                        .add(new DayItem(s.id(), name, s.status() == ScheduledStatus.DONE));
            }
            month.postValue(new Month(m, start, clock.today(), items));
        });
    }
}
