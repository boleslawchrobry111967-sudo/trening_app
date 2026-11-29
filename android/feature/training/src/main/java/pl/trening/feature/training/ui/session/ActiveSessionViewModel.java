package pl.trening.feature.training.ui.session;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.port.ExerciseRepository;
import pl.trening.domain.training.stats.PersonalRecord;
import pl.trening.domain.training.stats.SessionSummary;
import pl.trening.domain.training.usecase.SessionService;
import pl.trening.domain.training.usecase.SessionService.SetInput;
import pl.trening.domain.training.usecase.SessionView;
import pl.trening.feature.training.timer.RestTimer;

/**
 * Aktywny trening (T029, T051): odhaczanie serii jednym dotknięciem, poprawka faktycznego wykonania,
 * dodawanie ćwiczeń w treningu od zera, zakończenie z podsumowaniem. Zapis poza wątkiem UI.
 */
@HiltViewModel
public final class ActiveSessionViewModel extends AndroidViewModel {

    /** Gotowe podsumowanie do pokazania (jednorazowe zdarzenie). */
    public record Finished(SessionSummary summary, List<String> recordLines) {}

    private final SessionService sessions;
    private final ExerciseRepository exercises;
    private final AppExecutors executors;
    private final MutableLiveData<SessionView> view = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Finished> finished = new MutableLiveData<>();
    private final MutableLiveData<Long> restEndsAt = new MutableLiveData<>();
    private final List<String> addedExercises = new ArrayList<>();
    private volatile String sessionId;
    private boolean opened;

    @Inject
    ActiveSessionViewModel(@NonNull Application app, SessionService sessions, ExerciseRepository exercises,
                           AppExecutors executors) {
        super(app);
        this.sessions = sessions;
        this.exercises = exercises;
        this.executors = executors;
    }

    public LiveData<SessionView> view() { return view; }

    public LiveData<String> error() { return error; }

    public LiveData<Finished> finished() { return finished; }

    /** Czas końca przerwy (epoch ms) albo null. */
    public LiveData<Long> restEndsAt() { return restEndsAt; }

    /** Wznawia trwającą sesję albo zaczyna nową (z kalendarza lub od zera). */
    public void open(String scheduledWorkoutId, boolean startNew) {
        if (opened) {
            return;
        }
        opened = true;
        io(() -> {
            WorkoutSession current = sessions.current().orElse(null);
            if (current == null && startNew) {
                current = sessions.start(scheduledWorkoutId);
            }
            if (current == null) {
                error.postValue("Brak trwającego treningu");
                return;
            }
            sessionId = current.id();
            reload();
        });
    }

    /** Odhaczenie serii z podpowiedzianymi wartościami (SC-001). */
    public void check(SessionView.ExerciseBlock block, SessionView.SetRow row) {
        log(block, row.suggestion());
    }

    public void log(SessionView.ExerciseBlock block, SetInput input) {
        io(() -> {
            sessions.logSet(sessionId, input);
            reload();
            startRest(block.restSec());
        });
    }

    public void addExercise(String exerciseId) {
        io(() -> {
            if (!addedExercises.contains(exerciseId)) {
                addedExercises.add(exerciseId);
            }
            reload();
        });
    }

    public void finish() {
        io(() -> {
            SessionSummary summary = sessions.finish(sessionId, null);
            RestTimer.cancel(getApplication());
            restEndsAt.postValue(null);
            List<String> lines = summary.newRecords().stream().map(this::describe).collect(Collectors.toList());
            finished.postValue(new Finished(summary, lines));
        });
    }

    public void abandon() {
        io(() -> {
            sessions.abandon(sessionId);
            RestTimer.cancel(getApplication());
            finished.postValue(new Finished(null, List.of()));
        });
    }

    public void stopRest() {
        RestTimer.cancel(getApplication());
        restEndsAt.setValue(null);
    }

    /** Ćwiczenia do wyboru w treningu od zera (na razie prosta lista; wyszukiwarka: T055, T057). */
    public void loadExercises(java.util.function.Consumer<List<Exercise>> onLoaded) {
        executors.io().execute(() -> {
            List<Exercise> all = exercises.findAll();
            android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
            main.post(() -> onLoaded.accept(all));
        });
    }

    private void startRest(int seconds) {
        RestTimer.start(getApplication(), seconds);
        restEndsAt.postValue(seconds > 0 ? System.currentTimeMillis() + seconds * 1000L : null);
    }

    private void reload() {
        SessionView v = sessions.view(sessionId, addedExercises);
        view.postValue(v);
    }

    private String describe(PersonalRecord r) {
        String name = exercises.findById(r.exerciseId()).map(Exercise::name).orElse("?");
        String what = switch (r.kind()) {
            case MAX_WEIGHT -> "największy ciężar " + pl.trening.feature.training.ui.Formats.kg(r.value()) + " kg";
            case MAX_ONE_REP_MAX -> "szacowany 1RM " + pl.trening.feature.training.ui.Formats.kg(r.value()) + " kg";
            case MAX_SET_VOLUME -> "objętość serii " + pl.trening.feature.training.ui.Formats.kg(r.value()) + " kg";
            case MAX_DURATION -> "najdłuższy czas " + Math.round(r.value()) + " s";
        };
        return name + ": " + what;
    }

    private void io(Runnable work) {
        executors.io().execute(() -> {
            try {
                work.run();
            } catch (ValidationException e) {
                error.postValue(String.join("\n", e.errors()));
            }
        });
    }
}
