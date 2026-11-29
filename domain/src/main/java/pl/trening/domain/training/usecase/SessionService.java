package pl.trening.domain.training.usecase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.Ids;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.ExerciseType;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.model.WorkoutExercise;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;
import pl.trening.domain.training.port.ExerciseRepository;
import pl.trening.domain.training.port.ScheduleRepository;
import pl.trening.domain.training.port.SessionRepository;
import pl.trening.domain.training.port.WorkoutRepository;
import pl.trening.domain.training.stats.PersonalRecord;
import pl.trening.domain.training.stats.SessionSummary;
import pl.trening.domain.training.stats.WorkoutStats;

/**
 * Przypadki użycia treningu na siłowni (US1). Odpowiada sekcji „Sesje treningowe” w contracts/rest-api.md.
 */
public final class SessionService {

    /** Faktyczne wykonanie serii wpisane przez użytkownika. */
    public record SetInput(String exerciseId, int exerciseOrder, int setNumber, Integer reps, Double weightKg,
                           Integer durationSec, Integer rir, String note, String plannedSetId) {
        public SetInput withRir(Integer newRir) {
            return new SetInput(exerciseId, exerciseOrder, setNumber, reps, weightKg, durationSec, newRir, note,
                    plannedSetId);
        }
    }

    private final SessionRepository sessions;
    private final ScheduleRepository schedule;
    private final ExerciseRepository exercises;
    private final Clock clock;
    private final WorkoutRepository workouts;

    /** Domyślna przerwa między seriami w treningu od zera (data-model.md: WorkoutExercise.restSec). */
    public static final int DEFAULT_REST_SEC = 90;

    public SessionService(SessionRepository sessions, ScheduleRepository schedule, ExerciseRepository exercises,
                          Clock clock) {
        this(sessions, schedule, exercises, null, clock);
    }

    /** @param workouts biblioteka treningów: nazwa i przerwy dla treningu z kalendarza (może być null) */
    public SessionService(SessionRepository sessions, ScheduleRepository schedule, ExerciseRepository exercises,
                          WorkoutRepository workouts, Clock clock) {
        this.sessions = sessions;
        this.schedule = schedule;
        this.exercises = exercises;
        this.workouts = workouts;
        this.clock = clock;
    }

    /**
     * Ekran trwającego treningu: ćwiczenia z planu i z zapisanych serii, plus {@code extraExerciseIds}
     * dodane właśnie w treningu od zera (jeszcze bez serii). Ćwiczenia bez planu dostają wiersz
     * „następna seria” z podpowiedzią z poprzedniego razu (FR-008).
     */
    public SessionView view(String sessionId, List<String> extraExerciseIds) {
        WorkoutSession session = session(sessionId);
        Workout workout = session.scheduledWorkoutId() == null || workouts == null ? null
                : schedule.findScheduled(session.scheduledWorkoutId())
                        .flatMap(s -> workouts.findById(s.workoutId())).orElse(null);
        Map<Integer, List<PlannedSet>> planned = new TreeMap<>();
        plannedSets(sessionId).forEach(p -> planned.computeIfAbsent(p.exerciseOrder(), k -> new ArrayList<>()).add(p));
        Map<Integer, List<WorkoutSet>> logged = new TreeMap<>();
        sessions.findSets(sessionId).forEach(w -> logged.computeIfAbsent(w.exerciseOrder(), k -> new ArrayList<>()).add(w));

        TreeMap<Integer, String> orderToExercise = new TreeMap<>();
        planned.forEach((order, list) -> orderToExercise.put(order, list.get(0).exerciseId()));
        logged.forEach((order, list) -> orderToExercise.putIfAbsent(order, list.get(0).exerciseId()));
        int nextOrder = orderToExercise.isEmpty() ? 0 : orderToExercise.lastKey() + 1;
        for (String extra : extraExerciseIds) {
            if (!orderToExercise.containsValue(extra)) {
                orderToExercise.put(nextOrder++, extra);
            }
        }

        List<SessionView.ExerciseBlock> blocks = new ArrayList<>();
        orderToExercise.forEach((order, exerciseId) -> exercises.findById(exerciseId).ifPresent(ex -> {
            List<PlannedSet> plan = planned.getOrDefault(order, List.of());
            List<WorkoutSet> done = logged.getOrDefault(order, List.of());
            blocks.add(new SessionView.ExerciseBlock(order, ex, restSec(workout, order, exerciseId), !plan.isEmpty(),
                    rows(ex, order, plan, done)));
        }));
        String title = workout != null ? workout.name() : null;
        return new SessionView(session, title, blocks);
    }

    private List<SessionView.SetRow> rows(Exercise ex, int order, List<PlannedSet> plan, List<WorkoutSet> done) {
        TreeMap<Integer, SessionView.SetRow> rows = new TreeMap<>();
        for (PlannedSet p : plan) {
            rows.put(p.setNumber(), new SessionView.SetRow(p.setNumber(), p, null, new SetInput(ex.id(), order,
                    p.setNumber(), p.reps(), p.weightKg(), p.durationSec(), p.rir(), null, p.id())));
        }
        WorkoutSet last = null;
        for (WorkoutSet w : done) {
            SessionView.SetRow old = rows.get(w.setNumber());
            rows.put(w.setNumber(), new SessionView.SetRow(w.setNumber(), old == null ? null : old.planned(), w,
                    old == null ? toInput(w) : old.suggestion()));
            last = w;
        }
        if (plan.isEmpty()) {
            int n = rows.isEmpty() ? 1 : rows.lastKey() + 1;
            WorkoutSet previous = sessions.findLastFinishedSet(ex.id(), n).orElse(last);
            SetInput suggestion = previous == null
                    ? new SetInput(ex.id(), order, n, null, null, null, null, null, null)
                    : new SetInput(ex.id(), order, n, previous.reps(), previous.weightKg(), previous.durationSec(),
                            previous.rir(), null, null);
            rows.put(n, new SessionView.SetRow(n, null, null, suggestion));
        }
        return new ArrayList<>(rows.values());
    }

    private static SetInput toInput(WorkoutSet w) {
        return new SetInput(w.exerciseId(), w.exerciseOrder(), w.setNumber(), w.reps(), w.weightKg(), w.durationSec(),
                w.rir(), w.note(), w.plannedSetId());
    }

    private static int restSec(Workout workout, int order, String exerciseId) {
        if (workout == null) {
            return DEFAULT_REST_SEC;
        }
        return workout.exercises().stream().filter(we -> we.position() == order && we.exerciseId().equals(exerciseId))
                .map(WorkoutExercise::restSec).findFirst().orElse(DEFAULT_REST_SEC);
    }

    /**
     * Rozpoczyna trening z kalendarza ({@code scheduledWorkoutId}) albo od zera ({@code null}).
     * Naraz może trwać tylko jedna sesja.
     */
    public WorkoutSession start(String scheduledWorkoutId) {
        if (sessions.findInProgress().isPresent()) {
            throw new ValidationException("Trwa już inny trening. Zakończ go albo porzuć.");
        }
        if (scheduledWorkoutId != null) {
            ScheduledWorkout s = schedule.findScheduled(scheduledWorkoutId)
                    .orElseThrow(() -> new ValidationException("Nie ma takiego treningu w kalendarzu"));
            if (!s.isPlanned()) {
                throw new ValidationException("Ten trening jest już wykonany");
            }
        }
        long now = clock.nowMillis();
        WorkoutSession session = new WorkoutSession(Ids.newId(), now, null, scheduledWorkoutId, null, now, false);
        sessions.saveSession(session);
        return session;
    }

    /** Trwająca sesja, także po zamknięciu aplikacji przez system. */
    public Optional<WorkoutSession> current() {
        return sessions.findInProgress();
    }

    /** Zaplanowane serie sesji z kalendarza (pusta lista dla treningu od zera). */
    public List<PlannedSet> plannedSets(String sessionId) {
        WorkoutSession session = session(sessionId);
        return session.scheduledWorkoutId() == null ? List.of() : schedule.findPlannedSets(session.scheduledWorkoutId());
    }

    /** Podpowiedź dla treningu od zera: ta sama seria z poprzedniego razu (FR-008). */
    public Optional<WorkoutSet> suggestion(String exerciseId, int setNumber) {
        return sessions.findLastFinishedSet(exerciseId, setNumber);
    }

    public List<WorkoutSet> sets(String sessionId) {
        return sessions.findSets(sessionId);
    }

    /** Odhaczenie zaplanowanej serii jednym dotknięciem: zapis z zaplanowanymi wartościami (SC-001). */
    public WorkoutSet checkPlannedSet(String sessionId, String plannedSetId) {
        PlannedSet p = schedule.findPlannedSet(plannedSetId)
                .orElseThrow(() -> new ValidationException("Nie ma takiej zaplanowanej serii"));
        return logSet(sessionId, new SetInput(p.exerciseId(), p.exerciseOrder(), p.setNumber(), p.reps(), p.weightKg(),
                p.durationSec(), p.rir(), null, p.id()));
    }

    /**
     * Zapis serii z faktycznym wykonaniem (FR-007). Ponowny zapis tej samej serii (to samo ćwiczenie i numer)
     * nadpisuje poprzedni. Plan na kolejne sesje się nie zmienia (decyzja 4b).
     */
    public WorkoutSet logSet(String sessionId, SetInput in) {
        WorkoutSession session = session(sessionId);
        if (!session.inProgress()) {
            throw new ValidationException("Trening jest już zakończony");
        }
        Exercise exercise = exercises.findById(in.exerciseId())
                .orElseThrow(() -> new ValidationException("Nie ma takiego ćwiczenia"));
        validate(exercise.type(), in);
        long now = clock.nowMillis();
        String id = sessions.findSets(sessionId).stream()
                .filter(s -> s.exerciseOrder() == in.exerciseOrder() && s.setNumber() == in.setNumber())
                .map(WorkoutSet::id).findFirst().orElseGet(Ids::newId);
        WorkoutSet set = new WorkoutSet(id, sessionId, in.exerciseId(), in.exerciseOrder(), in.setNumber(), in.reps(),
                in.weightKg(), in.durationSec(), in.rir(), in.note(), now, in.plannedSetId(), now, false);
        sessions.saveSet(set);
        return set;
    }

    /** Odhaczenie całego treningu: zapis końca, oznaczenie w kalendarzu i podsumowanie z rekordami. */
    public SessionSummary finish(String sessionId, String note) {
        WorkoutSession session = session(sessionId);
        if (!session.inProgress()) {
            throw new ValidationException("Trening jest już zakończony");
        }
        long now = clock.nowMillis();
        List<WorkoutSet> sets = sessions.findSets(sessionId);
        List<PersonalRecord> records = WorkoutStats.newRecords(sets, sessions::findFinishedSetsForExercise);
        sessions.saveSession(session.finished(now, note));
        if (session.scheduledWorkoutId() != null) {
            schedule.findScheduled(session.scheduledWorkoutId())
                    .ifPresent(s -> schedule.saveScheduled(List.of(s.done(sessionId, now))));
        }
        return WorkoutStats.summarize(session.startedAt(), now, sets, records);
    }

    /** Porzucenie treningu (soft delete); zaplanowany trening zostaje w kalendarzu. */
    public void abandon(String sessionId) {
        WorkoutSession session = session(sessionId);
        sessions.saveSession(session.abandoned(clock.nowMillis()));
    }

    private WorkoutSession session(String id) {
        return sessions.findSession(id).orElseThrow(() -> new ValidationException("Nie ma takiej sesji"));
    }

    private static void validate(ExerciseType type, SetInput in) {
        List<String> errors = new ArrayList<>();
        if (in.setNumber() < 1) errors.add("Numer serii musi być >= 1");
        switch (type) {
            case WEIGHT -> {
                if (in.reps() == null) errors.add("Podaj liczbę powtórzeń");
                if (in.weightKg() == null) errors.add("Podaj ciężar");
            }
            case BODYWEIGHT -> {
                if (in.reps() == null) errors.add("Podaj liczbę powtórzeń");
            }
            case TIME -> {
                if (in.durationSec() == null) errors.add("Podaj czas");
            }
        }
        if (in.reps() != null && (in.reps() < 1 || in.reps() > 100)) errors.add("Powtórzenia muszą mieć 1–100");
        if (in.weightKg() != null && in.weightKg() < 0) errors.add("Ciężar nie może być ujemny");
        if (in.durationSec() != null && in.durationSec() <= 0) errors.add("Czas musi być > 0");
        if (in.rir() != null && (in.rir() < 0 || in.rir() > 5)) errors.add("RIR musi mieć 0–5");
        if (in.note() != null && in.note().length() > 200) errors.add("Notatka może mieć do 200 znaków");
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
