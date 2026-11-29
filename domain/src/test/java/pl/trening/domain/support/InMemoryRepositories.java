package pl.trening.domain.support;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import pl.trening.domain.common.Clock;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.ActivePlanStatus;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.TrainingMax;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;
import pl.trening.domain.training.port.ExerciseRepository;
import pl.trening.domain.training.port.PlanRepository;
import pl.trening.domain.training.port.ScheduleRepository;
import pl.trening.domain.training.port.SessionRepository;
import pl.trening.domain.training.port.WorkoutRepository;

/** Implementacje portów w pamięci: testy na PC bez Androida i bez bazy (constitution.md, zasada VII). */
public final class InMemoryRepositories {

    public final Exercises exercises = new Exercises();
    public final Workouts workouts = new Workouts();
    public final Plans plans = new Plans();
    public final Schedule schedule = new Schedule();
    public final Sessions sessions = new Sessions();
    public final FixedClock clock = new FixedClock(LocalDate.of(2026, 11, 30));

    /** Zegar, który można przestawiać w testach. */
    public static final class FixedClock implements Clock {
        private LocalDate today;
        private long millis = 1_000_000L;

        public FixedClock(LocalDate today) { this.today = today; }

        public void setToday(LocalDate date) { today = date; millis += 86_400_000L; }

        public void advanceMillis(long ms) { millis += ms; }

        @Override public long nowMillis() { return millis; }

        @Override public LocalDate today() { return today; }
    }

    public static final class Exercises implements ExerciseRepository {
        private final Map<String, Exercise> byId = new LinkedHashMap<>();

        @Override public Optional<Exercise> findById(String id) { return Optional.ofNullable(byId.get(id)); }

        @Override public Optional<Exercise> findByKeyOrName(String keyOrName) {
            String k = keyOrName.toLowerCase(Locale.ROOT);
            return byId.values().stream().filter(e -> !e.deleted())
                    .filter(e -> k.equals(e.key()) || e.name().toLowerCase(Locale.ROOT).equals(k)).findFirst();
        }

        @Override public List<Exercise> findAll() { return List.copyOf(byId.values()); }

        @Override public void save(Exercise exercise) { byId.put(exercise.id(), exercise); }
    }

    public static final class Workouts implements WorkoutRepository {
        private final Map<String, Workout> byId = new LinkedHashMap<>();

        @Override public Optional<Workout> findById(String id) { return Optional.ofNullable(byId.get(id)); }

        @Override public List<Workout> findAll() { return List.copyOf(byId.values()); }

        @Override public void save(Workout workout) { byId.put(workout.id(), workout); }
    }

    public static final class Plans implements PlanRepository {
        private final Map<String, PlanTemplate> templates = new LinkedHashMap<>();
        private final Map<String, TrainingMax> maxes = new LinkedHashMap<>();
        private final Map<String, ActivePlan> active = new LinkedHashMap<>();

        @Override public Optional<PlanTemplate> findTemplate(String id) { return Optional.ofNullable(templates.get(id)); }

        @Override public List<PlanTemplate> findAllTemplates() { return List.copyOf(templates.values()); }

        @Override public void saveTemplate(PlanTemplate t) { templates.put(t.id(), t); }

        @Override public Optional<TrainingMax> findTrainingMax(String exerciseId) {
            return Optional.ofNullable(maxes.get(exerciseId));
        }

        @Override public void saveTrainingMax(TrainingMax tm) { maxes.put(tm.exerciseId(), tm); }

        @Override public Optional<ActivePlan> findActivePlan() {
            return active.values().stream().filter(p -> p.status() == ActivePlanStatus.ACTIVE && !p.deleted()).findFirst();
        }

        @Override public void saveActivePlan(ActivePlan plan) { active.put(plan.id(), plan); }
    }

    public static final class Schedule implements ScheduleRepository {
        private final Map<String, ScheduledWorkout> scheduled = new LinkedHashMap<>();
        private final Map<String, PlannedSet> sets = new LinkedHashMap<>();

        @Override public List<ScheduledWorkout> findByActivePlan(String activePlanId) {
            return scheduled.values().stream().filter(s -> s.activePlanId().equals(activePlanId) && !s.deleted())
                    .sorted(Comparator.comparingInt(ScheduledWorkout::sequence)).toList();
        }

        @Override public Optional<ScheduledWorkout> findScheduled(String id) {
            return Optional.ofNullable(scheduled.get(id));
        }

        @Override public void saveScheduled(List<ScheduledWorkout> list) { list.forEach(s -> scheduled.put(s.id(), s)); }

        @Override public List<PlannedSet> findPlannedSets(String scheduledWorkoutId) {
            return sets.values().stream().filter(p -> p.scheduledWorkoutId().equals(scheduledWorkoutId) && !p.deleted())
                    .sorted(Comparator.comparingInt(PlannedSet::exerciseOrder).thenComparingInt(PlannedSet::setNumber))
                    .toList();
        }

        @Override public Optional<PlannedSet> findPlannedSet(String id) { return Optional.ofNullable(sets.get(id)); }

        @Override public void savePlannedSets(List<PlannedSet> list) { list.forEach(p -> sets.put(p.id(), p)); }
    }

    public static final class Sessions implements SessionRepository {
        private final Map<String, WorkoutSession> sessions = new LinkedHashMap<>();
        private final Map<String, WorkoutSet> sets = new LinkedHashMap<>();

        @Override public Optional<WorkoutSession> findSession(String id) { return Optional.ofNullable(sessions.get(id)); }

        @Override public Optional<WorkoutSession> findInProgress() {
            return sessions.values().stream().filter(WorkoutSession::inProgress).findFirst();
        }

        @Override public void saveSession(WorkoutSession s) { sessions.put(s.id(), s); }

        @Override public List<WorkoutSet> findSets(String sessionId) {
            return sets.values().stream().filter(s -> s.sessionId().equals(sessionId) && !s.deleted())
                    .sorted(Comparator.comparingInt(WorkoutSet::exerciseOrder).thenComparingInt(WorkoutSet::setNumber))
                    .toList();
        }

        @Override public void saveSet(WorkoutSet set) { sets.put(set.id(), set); }

        @Override public Optional<WorkoutSet> findLastFinishedSet(String exerciseId, int setNumber) {
            return finished(exerciseId).stream().filter(s -> s.setNumber() == setNumber)
                    .max(Comparator.comparingLong(WorkoutSet::completedAt));
        }

        @Override public List<WorkoutSet> findFinishedSetsForExercise(String exerciseId) {
            return finished(exerciseId);
        }

        private List<WorkoutSet> finished(String exerciseId) {
            List<WorkoutSet> out = new ArrayList<>();
            for (WorkoutSet s : sets.values()) {
                WorkoutSession session = sessions.get(s.sessionId());
                if (s.exerciseId().equals(exerciseId) && !s.deleted() && session != null && !session.deleted()
                        && session.endedAt() != null) {
                    out.add(s);
                }
            }
            return out;
        }
    }

    /** Biblioteka z wbudowanymi ćwiczeniami. */
    public InMemoryRepositories withBuiltInExercises() {
        pl.trening.domain.training.builtin.BuiltInCatalog.exercises().forEach(exercises::save);
        return this;
    }
}
