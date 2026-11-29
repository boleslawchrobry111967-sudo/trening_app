package pl.trening.domain.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.support.InMemoryRepositories;
import pl.trening.domain.training.builtin.BuiltInCatalog;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;
import pl.trening.domain.training.stats.PersonalRecord;
import pl.trening.domain.training.stats.SessionSummary;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.domain.training.usecase.SessionService;
import pl.trening.domain.training.usecase.SessionService.SetInput;
import pl.trening.domain.training.usecase.SessionView;

class SessionServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    private InMemoryRepositories repos;
    private PlanService plans;
    private SessionService sessions;
    private String bench;
    private String plank;

    @BeforeEach
    void setUp() {
        repos = new InMemoryRepositories().withBuiltInExercises();
        plans = new PlanService(repos.exercises, repos.workouts, repos.plans, repos.schedule, repos.clock);
        sessions = new SessionService(repos.sessions, repos.schedule, repos.exercises, repos.clock);
        bench = repos.exercises.findByKeyOrName("bench-press").orElseThrow().id();
        plank = repos.exercises.findByKeyOrName("plank").orElseThrow().id();
    }

    private SetInput benchSet(int setNumber, int reps, double kg) {
        return new SetInput(bench, 0, setNumber, reps, kg, null, 2, null, null);
    }

    @Test
    void workoutFromScratchWithSummary() {
        WorkoutSession s = sessions.start(null);
        sessions.logSet(s.id(), benchSet(1, 5, 80));
        sessions.logSet(s.id(), benchSet(2, 5, 80));
        sessions.logSet(s.id(), benchSet(3, 4, 80));
        repos.clock.advanceMillis(3_600_000);
        SessionSummary summary = sessions.finish(s.id(), null);
        assertEquals(3, summary.setCount());
        assertEquals(1120.0, summary.volumeKg());
        assertEquals(3_600_000, summary.durationMillis());
        assertTrue(summary.newRecords().isEmpty(), "pierwsze wykonanie to nie rekord");
    }

    @Test
    void onlyOneSessionAtATimeAndResumeAfterRestart() {
        WorkoutSession s = sessions.start(null);
        assertThrows(ValidationException.class, () -> sessions.start(null));
        assertEquals(s.id(), sessions.current().orElseThrow().id());
    }

    @Test
    void suggestionFromPreviousWorkout() {
        WorkoutSession first = sessions.start(null);
        sessions.logSet(first.id(), benchSet(1, 5, 82.5));
        sessions.finish(first.id(), null);
        WorkoutSet hint = sessions.suggestion(bench, 1).orElseThrow();
        assertEquals(82.5, hint.weightKg());
        assertEquals(5, hint.reps());
    }

    @Test
    void newRecordIsDetected() {
        WorkoutSession first = sessions.start(null);
        sessions.logSet(first.id(), benchSet(1, 5, 80));
        sessions.finish(first.id(), null);
        WorkoutSession second = sessions.start(null);
        sessions.logSet(second.id(), benchSet(1, 5, 85));
        SessionSummary summary = sessions.finish(second.id(), null);
        assertTrue(summary.newRecords().stream().anyMatch(r -> r.kind() == PersonalRecord.Kind.MAX_WEIGHT
                && r.value() == 85.0));
    }

    @Test
    void validationByExerciseType() {
        WorkoutSession s = sessions.start(null);
        assertThrows(ValidationException.class,
                () -> sessions.logSet(s.id(), new SetInput(bench, 0, 1, 5, null, null, null, null, null)));
        assertThrows(ValidationException.class,
                () -> sessions.logSet(s.id(), new SetInput(plank, 1, 1, null, null, null, null, null, null)));
        sessions.logSet(s.id(), new SetInput(plank, 1, 1, null, null, 60, null, null, null));
        assertThrows(ValidationException.class, () -> sessions.logSet(s.id(), benchSet(1, 5, 80).withRir(7)));
    }

    @Test
    void workoutFromCalendarCheckOffActualAndDone() {
        PlanTemplate pushPull = plans.importTemplate(BuiltInCatalog.planTemplatesJson().get(0), true);
        plans.activate(pushPull.id(), MONDAY);
        ScheduledWorkout today = plans.nextWorkout().orElseThrow();
        WorkoutSession s = sessions.start(today.id());
        List<PlannedSet> planned = sessions.plannedSets(s.id());
        PlannedSet first = planned.get(0);
        assertEquals(6, first.reps());
        assertEquals(100.0, first.weightKg());

        WorkoutSet checked = sessions.checkPlannedSet(s.id(), first.id());
        assertEquals(100.0, checked.weightKg(), "odhaczenie jednym dotknięciem = wartości z planu");
        // druga seria: zrobione 4 zamiast 6
        PlannedSet second = planned.get(1);
        sessions.logSet(s.id(), new SetInput(second.exerciseId(), second.exerciseOrder(), second.setNumber(), 4,
                100.0, null, 0, "ciężko", second.id()));
        sessions.finish(s.id(), null);

        ScheduledWorkout done = repos.schedule.findScheduled(today.id()).orElseThrow();
        assertEquals(ScheduledStatus.DONE, done.status());
        assertEquals(s.id(), done.sessionId());
        // kolejne A (A2) bez zmian
        ScheduledWorkout nextA = plans.calendar(MONDAY, MONDAY.plusDays(13)).get(2);
        assertEquals(4, plans.plannedSets(nextA.id()).get(0).reps());
        assertEquals(105.0, plans.plannedSets(nextA.id()).get(0).weightKg());
    }

    @Test
    void viewOfCalendarWorkoutShowsPlanProgressAndRest() {
        SessionService withWorkouts = new SessionService(repos.sessions, repos.schedule, repos.exercises,
                repos.workouts, repos.clock);
        PlanTemplate pushPull = plans.importTemplate(BuiltInCatalog.planTemplatesJson().get(0), true);
        plans.activate(pushPull.id(), MONDAY);
        WorkoutSession s = withWorkouts.start(plans.nextWorkout().orElseThrow().id());
        PlannedSet first = withWorkouts.plannedSets(s.id()).get(0);
        withWorkouts.checkPlannedSet(s.id(), first.id());

        SessionView view = withWorkouts.view(s.id(), List.of());
        assertEquals("A Push", view.title());
        SessionView.ExerciseBlock benchBlock = view.exercises().get(0);
        assertEquals(bench, benchBlock.exercise().id());
        assertEquals(180, benchBlock.restSec());
        assertTrue(benchBlock.sets().get(0).done());
        assertFalse(benchBlock.sets().get(1).done());
        assertEquals(first.weightKg(), benchBlock.sets().get(1).suggestion().weightKg());
        assertFalse(benchBlock.complete());
    }

    @Test
    void viewOfFreeWorkoutSuggestsNextSetFromLastTime() {
        WorkoutSession first = sessions.start(null);
        sessions.logSet(first.id(), benchSet(1, 5, 80));
        sessions.logSet(first.id(), benchSet(2, 5, 82.5));
        sessions.finish(first.id(), null);

        WorkoutSession s = sessions.start(null);
        SessionView empty = sessions.view(s.id(), List.of(bench));
        assertEquals(1, empty.exercises().size());
        SessionView.SetRow next = empty.exercises().get(0).sets().get(0);
        assertEquals(1, next.setNumber());
        assertEquals(80.0, next.suggestion().weightKg(), "podpowiedź z poprzedniego razu");
        assertEquals(SessionService.DEFAULT_REST_SEC, empty.exercises().get(0).restSec());

        sessions.logSet(s.id(), next.suggestion());
        SessionView after = sessions.view(s.id(), List.of(bench, plank));
        assertEquals(2, after.exercises().size());
        SessionView.ExerciseBlock benchBlock = after.exercises().get(0);
        assertTrue(benchBlock.complete());
        assertEquals(2, benchBlock.sets().size(), "zapisana seria + następna");
        assertEquals(82.5, benchBlock.sets().get(1).suggestion().weightKg());
        assertEquals(plank, after.exercises().get(1).exercise().id());
    }

    @Test
    void cannotStartDoneWorkoutOrLogAfterFinish() {
        PlanTemplate pushPull = plans.importTemplate(BuiltInCatalog.planTemplatesJson().get(0), true);
        plans.activate(pushPull.id(), MONDAY);
        ScheduledWorkout today = plans.nextWorkout().orElseThrow();
        WorkoutSession s = sessions.start(today.id());
        sessions.finish(s.id(), null);
        assertThrows(ValidationException.class, () -> sessions.start(today.id()));
        assertThrows(ValidationException.class, () -> sessions.logSet(s.id(), benchSet(1, 5, 80)));
    }

    @Test
    void relogSameSetOverwrites() {
        WorkoutSession s = sessions.start(null);
        sessions.logSet(s.id(), benchSet(1, 5, 80));
        sessions.logSet(s.id(), benchSet(1, 6, 80));
        assertEquals(1, sessions.sets(s.id()).size());
        assertEquals(6, sessions.sets(s.id()).get(0).reps());
    }

    @Test
    void abandonedSessionIsGoneAndWorkoutStaysPlanned() {
        WorkoutSession s = sessions.start(null);
        sessions.abandon(s.id());
        assertTrue(sessions.current().isEmpty());
    }
}
