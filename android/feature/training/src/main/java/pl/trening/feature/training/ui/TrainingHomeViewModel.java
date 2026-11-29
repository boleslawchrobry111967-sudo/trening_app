package pl.trening.feature.training.ui;

import android.content.Context;
import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import dagger.hilt.android.qualifiers.ApplicationContext;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.domain.training.usecase.SessionService;
import pl.trening.feature.training.R;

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
    private final MutableLiveData<String> notice = new MutableLiveData<>();
    private final Context context;
    private final TransactionRunner tx;

    @Inject
    TrainingHomeViewModel(@ApplicationContext Context context, PlanService plans, SessionService sessions,
                          Clock clock, AppExecutors executors, TransactionRunner tx) {
        this.context = context;
        this.tx = tx;
        this.plans = plans;
        this.sessions = sessions;
        this.clock = clock;
        this.executors = executors;
        refresh();
    }

    private boolean upcomingExpanded;

    public boolean isUpcomingExpanded() {
        return upcomingExpanded;
    }

    public void setUpcomingExpanded(boolean expanded) {
        upcomingExpanded = expanded;
    }

    public LiveData<State> state() {
        return state;
    }

    public void refresh() {
        executors.io().execute(() -> state.postValue(load(null)));
    }

    /** Krótki komunikat po wczytaniu lub zapisie pliku (jednorazowy). */
    public LiveData<String> notice() {
        return notice;
    }

    /**
     * Wczytanie szablonu z pliku JSON (contracts/plan-template-format.md). Całość w jednej transakcji:
     * uszkodzony plik nie zmienia danych (quickstart.md, scenariusz 6e).
     */
    public void importFromFile(Uri uri) {
        executors.io().execute(() -> {
            try {
                String json = read(uri);
                PlanTemplate t = tx.inTransaction(() -> plans.importTemplate(json, false));
                notice.postValue(context.getString(R.string.plan_imported, t.name()));
                state.postValue(load(null));
            } catch (ValidationException e) {
                state.postValue(load(context.getString(R.string.plan_import_failed) + "\n• "
                        + String.join("\n• ", e.errors())));
            } catch (IOException | RuntimeException e) {
                state.postValue(load(context.getString(R.string.plan_file_error)));
            }
        });
    }

    /** Zapis szablonu do pliku JSON, np. żeby przekazać plan znajomemu albo poprawić go na komputerze. */
    public void exportToFile(String templateId, Uri uri) {
        executors.io().execute(() -> {
            try (OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) {
                    throw new IOException("brak pliku");
                }
                out.write(plans.exportTemplate(templateId).getBytes(StandardCharsets.UTF_8));
                notice.postValue(context.getString(R.string.plan_exported));
            } catch (IOException | RuntimeException e) {
                state.postValue(load(context.getString(R.string.plan_file_error)));
            }
        });
    }

    private String read(Uri uri) throws IOException {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("brak pliku");
            }
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
                if (buf.size() > 1_000_000) {
                    throw new ValidationException("Plik jest za duży jak na szablon planu (ponad 1 MB)");
                }
            }
            return buf.toString(StandardCharsets.UTF_8.name());
        }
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
