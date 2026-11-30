package pl.trening.domain.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.support.InMemoryRepositories;
import pl.trening.domain.training.builtin.BuiltInCatalog;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.usecase.PlanDraft;
import pl.trening.domain.training.usecase.PlanService;

/** Scenariusz Bolesława od początku do końca na PC (quickstart.md, scenariusze 6–6d). */
class PlanServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    private InMemoryRepositories repos;
    private PlanService service;
    private PlanTemplate pushPull;

    @BeforeEach
    void setUp() {
        repos = new InMemoryRepositories().withBuiltInExercises();
        service = new PlanService(repos.exercises, repos.workouts, repos.plans, repos.schedule, repos.clock);
        pushPull = service.importTemplate(BuiltInCatalog.planTemplatesJson().get(0), true);
    }

    private String benchId() {
        return repos.exercises.findByKeyOrName("bench-press").orElseThrow().id();
    }

    private List<PlannedSet> benchSets(ScheduledWorkout s) {
        return service.plannedSets(s.id()).stream().filter(p -> p.exerciseId().equals(benchId())).toList();
    }

    @Test
    void activatingPlanFillsCalendarWithConcreteWeights() {
        service.activate(pushPull.id(), MONDAY);
        List<ScheduledWorkout> cal = service.calendar(MONDAY, MONDAY.plusDays(13));
        assertEquals(List.of(MONDAY, MONDAY.plusDays(2), MONDAY.plusDays(5), MONDAY.plusDays(7),
                MONDAY.plusDays(10), MONDAY.plusDays(12)), cal.stream().map(ScheduledWorkout::date).toList());

        ScheduledWorkout thirdA = cal.get(4);
        assertEquals(3, thirdA.sessionIndex());
        List<PlannedSet> bench = benchSets(thirdA);
        assertEquals(3, bench.size());
        assertEquals(2, bench.get(0).reps());
        assertEquals(110.0, bench.get(0).weightKg(), "A3 = 2 × 110 kg");
    }

    @Test
    void listsTemplatesAndActivePlanForScreens() {
        BuiltInCatalog.planTemplatesJson().stream().skip(1).forEach(json -> service.importTemplate(json, true));
        assertEquals(4, service.templates().size());
        assertTrue(service.activePlan().isEmpty());
        ActivePlan plan = service.activate(pushPull.id(), MONDAY);
        assertEquals(plan.id(), service.activePlan().orElseThrow().id());
        ScheduledWorkout first = service.nextWorkout().orElseThrow();
        assertEquals("A Push", service.findWorkout(first.workoutId()).orElseThrow().name());
        assertEquals(first, service.scheduled(first.id()).orElseThrow());
    }

    @Test
    void introAsksForMainLiftMaxesAndUsesThem() {
        PlanTemplate fiveThreeOne = service.importTemplate(BuiltInCatalog.planTemplatesJson().get(2), true);
        List<PlanService.MainLift> lifts = service.mainLifts(fiveThreeOne.id());
        assertEquals(4, lifts.size(), "przysiad, wyciskanie, martwy, OHP");
        String squat = repos.exercises.findByKeyOrName("squat").orElseThrow().id();
        assertEquals(squat, lifts.get(0).exerciseId());
        assertEquals(100.0, lifts.get(0).trainingMaxKg(), "podpowiedź z szablonu");

        assertThrows(ValidationException.class, () -> service.activate(fiveThreeOne.id(), MONDAY, Map.of(squat, 140.0)));

        Map<String, Double> maxes = new java.util.HashMap<>();
        lifts.forEach(l -> maxes.put(l.exerciseId(), l.trainingMaxKg()));
        maxes.put(squat, 140.0);
        service.activate(fiveThreeOne.id(), MONDAY, maxes);
        PlannedSet firstSquat = service.plannedSets(service.nextWorkout().orElseThrow().id()).stream()
                .filter(p -> p.exerciseId().equals(squat)).findFirst().orElseThrow();
        assertEquals(140.0, repos.plans.findTrainingMax(squat).orElseThrow().weightKg());
        assertTrue(firstSquat.weightKg() > 80, "ciężar liczony od nowego maksa 140 kg, nie od 100");
        assertEquals(4, service.mainLifts(pushPull.id()).size(), "Push Pull: wyciskanie, OHP, martwy, wiosłowanie");
    }

    @Test
    void poliquin642531WeeksFromTrainingMax() {
        PlanTemplate plan = service.importTemplate(BuiltInCatalog.planTemplatesJson().get(3), true);
        assertEquals("6-4-2-5-3-1", plan.name());
        List<PlanService.MainLift> lifts = service.mainLifts(plan.id());
        assertEquals(6, lifts.size(), "po dwa główne boje na trening");
        String incline = repos.exercises.findByKeyOrName("incline-bench-press").orElseThrow().id();
        Map<String, Double> maxes = new java.util.HashMap<>();
        lifts.forEach(l -> maxes.put(l.exerciseId(), l.trainingMaxKg()));
        maxes.put(incline, 100.0);
        service.activate(plan.id(), MONDAY, maxes);

        List<ScheduledWorkout> mondays = service.calendar(MONDAY, MONDAY.plusDays(41)).stream()
                .filter(s -> s.date().getDayOfWeek() == java.time.DayOfWeek.MONDAY).toList();
        assertEquals(6, mondays.size(), "6 tygodni");
        List<PlannedSet> week1 = inclineSets(mondays.get(0), incline);
        assertEquals(List.of(6), week1.stream().map(PlannedSet::reps).toList(), "tydz. 1: tylko 6RM");
        assertEquals(80.0, week1.get(0).weightKg(), "6RM ≈ 80%");
        List<PlannedSet> week3 = inclineSets(mondays.get(2), incline);
        assertEquals(List.of(2, 8, 12), week3.stream().map(PlannedSet::reps).toList());
        assertEquals(90.0, week3.get(0).weightKg(), "2RM ≈ 90%");
        assertEquals(85.0, inclineSets(mondays.get(3), incline).get(0).weightKg(), "tydz. 4: 5 powt. ciężarem 4RM");
        assertEquals(100.0, inclineSets(mondays.get(5), incline).get(0).weightKg(), "tydz. 6: test 1RM");
    }

    @Test
    void draftChangesStartAsOwnCopyAndLeaveOriginal() {
        PlanTemplate plan = service.importTemplate(BuiltInCatalog.planTemplatesJson().get(3), true);
        PlanDraft draft = service.draft(plan.id());
        assertEquals(List.of("Poniedziałek", "Środa", "Piątek"),
                draft.workouts().stream().map(PlanDraft.DraftWorkout::name).toList());
        assertEquals("1×6 @80% RIR1", draft.sessionLines(0, 0).get(0));
        assertFalse(draft.changed());

        String incline = repos.exercises.findByKeyOrName("incline-bench-press").orElseThrow().id();
        var bench = repos.exercises.findByKeyOrName("bench-press").orElseThrow();
        assertEquals(incline, draft.replaceExercise(0, 0, bench));
        draft.setSessions(0, 0, List.of("6 @75%", "", "3×5 @80% RIR1"));
        draft.removeExercise(1, draft.workouts().get(1).exercises().size() - 1);
        assertTrue(draft.changed());
        assertTrue(service.mainLifts(draft).stream().anyMatch(l -> l.exerciseId().equals(bench.id())));

        Map<String, Double> maxes = new java.util.HashMap<>();
        service.mainLifts(draft).forEach(l -> maxes.put(l.exerciseId(), l.trainingMaxKg()));
        maxes.put(bench.id(), 100.0);
        ActivePlan active = service.activate(draft, MONDAY, maxes);

        PlanTemplate copy = repos.plans.findTemplate(active.planTemplateId()).orElseThrow();
        assertEquals("6-4-2-5-3-1 (moja)", copy.name());
        assertFalse(copy.builtIn());
        ScheduledWorkout first = service.calendar(MONDAY, MONDAY).get(0);
        List<PlannedSet> sets = inclineSets(first, bench.id());
        assertEquals(List.of(6), sets.stream().map(PlannedSet::reps).toList());
        assertEquals(75.0, sets.get(0).weightKg());
        assertTrue(inclineSets(first, incline).isEmpty());
        assertEquals(incline, service.draft(plan.id()).exercise(0, 0).exerciseId(), "oryginał bez zmian");
    }

    @Test
    void draftValidatesSessions() {
        PlanDraft draft = service.draft(pushPull.id());
        assertThrows(ValidationException.class, () -> draft.setSessions(0, 0, List.of("abc")));
        assertThrows(ValidationException.class, () -> draft.setSessions(0, 0, List.of(" ")));
        assertFalse(draft.changed());
        ActivePlan active = service.activate(draft, MONDAY,
                Map.of(benchId(), 125.0, idOf("overhead-press"), 60.0, idOf("deadlift"), 160.0, idOf("barbell-row"), 90.0));
        assertEquals(pushPull.id(), active.planTemplateId(), "bez zmian startuje oryginał");
    }

    private String idOf(String key) {
        return repos.exercises.findByKeyOrName(key).orElseThrow().id();
    }

    private List<PlannedSet> inclineSets(ScheduledWorkout s, String exerciseId) {
        return service.plannedSets(s.id()).stream().filter(p -> p.exerciseId().equals(exerciseId)).toList();
    }

    @Test
    void percentProgressionUsesTrainingMax() {
        service.activate(pushPull.id(), MONDAY);
        ScheduledWorkout firstB = service.calendar(MONDAY, MONDAY.plusDays(3)).get(1);
        String rowId = repos.exercises.findByKeyOrName("barbell-row").orElseThrow().id();
        PlannedSet row = service.plannedSets(firstB.id()).stream().filter(p -> p.exerciseId().equals(rowId))
                .findFirst().orElseThrow();
        assertEquals(62.5, row.weightKg(), "70% z 90 kg = 63 → 62,5");
    }

    @Test
    void missedDayShiftsCalendar() {
        service.activate(pushPull.id(), MONDAY);
        repos.clock.setToday(MONDAY.plusDays(1));
        service.maintain();
        List<ScheduledWorkout> cal = service.calendar(MONDAY, MONDAY.plusDays(13));
        assertEquals(MONDAY.plusDays(1), cal.get(0).date());
        assertEquals(MONDAY.plusDays(3), cal.get(1).date());
        assertEquals(110.0, benchSets(cal.get(4)).get(0).weightKg(), "progresja bez zmian po przesunięciu");
    }

    @Test
    void manualEditSurvivesTrainingMaxChange() {
        service.activate(pushPull.id(), MONDAY);
        ScheduledWorkout firstB = service.calendar(MONDAY, MONDAY.plusDays(3)).get(1);
        String rowId = repos.exercises.findByKeyOrName("barbell-row").orElseThrow().id();
        List<PlannedSet> rows = service.plannedSets(firstB.id()).stream()
                .filter(p -> p.exerciseId().equals(rowId)).toList();
        service.editPlannedSet(rows.get(0).id(), 8, 60.0, 3);

        service.setTrainingMax(rowId, 100);
        List<PlannedSet> after = service.plannedSets(firstB.id()).stream()
                .filter(p -> p.exerciseId().equals(rowId)).toList();
        assertEquals(60.0, after.get(0).weightKg(), "ręczna poprawka zostaje");
        assertTrue(after.get(0).manuallyEdited());
        assertEquals(70.0, after.get(1).weightKg(), "pozostałe przeliczone: 70% ze 100");
    }

    @Test
    void manualMoveViaService() {
        service.activate(pushPull.id(), MONDAY);
        List<ScheduledWorkout> cal = service.calendar(MONDAY, MONDAY.plusDays(13));
        service.moveWorkout(cal.get(1).id(), MONDAY.plusDays(4));
        List<ScheduledWorkout> after = service.calendar(MONDAY, MONDAY.plusDays(20));
        assertEquals(MONDAY.plusDays(4), after.get(1).date());
        assertEquals(MONDAY.plusDays(7), after.get(2).date());
    }

    @Test
    void secondRoundAddsIncrement() {
        ActivePlan plan = service.activate(pushPull.id(), MONDAY);
        // 6 cykli × 2 treningi = 12 treningów w rundzie; trzynasty to A1 rundy 2
        List<ScheduledWorkout> all = repos.schedule.findByActivePlan(plan.id());
        assertTrue(all.size() >= 13, "kalendarz na 8 tygodni");
        ScheduledWorkout round2 = all.get(12);
        assertEquals(2, round2.round());
        assertEquals(1, round2.sessionIndex());
        assertEquals(102.5, benchSets(round2).get(0).weightKg(), "A1 rundy 2: 100 + 2,5 kg");
    }

    @Test
    void exportImportKeepsPlan() {
        String json = service.exportTemplate(pushPull.id());
        PlanTemplate copy = service.importTemplate(json, false);
        assertEquals(pushPull.cycle().size(), copy.cycle().size());
        assertFalse(copy.builtIn());
        assertEquals(2, repos.plans.findAllTemplates().size());
    }

    @Test
    void maintainWithoutActivePlanDoesNothing() {
        service.maintain();
        assertTrue(service.nextWorkout().isEmpty());
    }
}
