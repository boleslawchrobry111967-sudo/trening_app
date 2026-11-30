package pl.trening.domain.training.usecase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.Ids;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.ActivePlanStatus;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;
import pl.trening.domain.training.model.TrainingMax;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.model.WorkoutExercise;
import pl.trening.domain.training.plan.ParsedPlan;
import pl.trening.domain.training.plan.PlanTemplateParser;
import pl.trening.domain.training.plan.PlanTemplateWriter;
import pl.trening.domain.training.port.ExerciseRepository;
import pl.trening.domain.training.port.PlanRepository;
import pl.trening.domain.training.port.ScheduleRepository;
import pl.trening.domain.training.port.WorkoutRepository;
import pl.trening.domain.training.progression.ProgressionEngine;
import pl.trening.domain.training.schedule.ScheduleEngine;

/**
 * Przypadki użycia planów i kalendarza (US2). Każda metoda publiczna odpowiada endpointowi
 * z contracts/rest-api.md, sekcje „Treningi i szablony planów” oraz „Plan aktywny i kalendarz”.
 */
public final class PlanService {

    /** Na ile dni do przodu rozpisany jest kalendarz (research.md, punkt 14). */
    public static final int HORIZON_DAYS = 56;

    private final ExerciseRepository exercises;
    private final WorkoutRepository workouts;
    private final PlanRepository plans;
    private final ScheduleRepository schedule;
    private final Clock clock;
    private final ProgressionEngine progression = new ProgressionEngine();

    public PlanService(ExerciseRepository exercises, WorkoutRepository workouts, PlanRepository plans,
                       ScheduleRepository schedule, Clock clock) {
        this.exercises = exercises;
        this.workouts = workouts;
        this.plans = plans;
        this.schedule = schedule;
        this.clock = clock;
    }

    /** Wczytuje szablon JSON; nowe ćwiczenia trafiają do biblioteki jako własne. */
    public PlanTemplate importTemplate(String json, boolean builtIn) {
        long now = clock.nowMillis();
        ParsedPlan parsed = new PlanTemplateParser(exercises::findByKeyOrName, now).parse(json, builtIn);
        parsed.newExercises().forEach(exercises::save);
        parsed.workouts().forEach(workouts::save);
        parsed.trainingMaxes().forEach((exerciseId, kg) -> {
            if (plans.findTrainingMax(exerciseId).isEmpty()) {
                plans.saveTrainingMax(new TrainingMax(Ids.newId(), exerciseId, kg, now, false));
            }
        });
        plans.saveTemplate(parsed.template());
        return parsed.template();
    }

    public String exportTemplate(String templateId) {
        PlanTemplate template = template(templateId);
        Map<String, Workout> byId = new HashMap<>();
        Map<String, Double> maxes = new LinkedHashMap<>();
        template.cycle().stream().filter(s -> !s.isRest()).forEach(s -> byId.computeIfAbsent(s.workoutId(), this::workout));
        byId.values().forEach(w -> w.exercises().forEach(we ->
                plans.findTrainingMax(we.exerciseId()).ifPresent(tm -> maxes.put(we.exerciseId(), tm.weightKg()))));
        return new PlanTemplateWriter().write(template, byId, id -> exercises.findById(id)
                .map(e -> e.key() != null ? e.key() : e.name()).orElse(id), maxes);
    }

    /** Główny bój planu: ćwiczenie liczone od maksa treningowego, z obecnym maksem (może być null). */
    public record MainLift(String exerciseId, String name, Double trainingMaxKg) {}

    /**
     * Główne boje planu do wprowadzenia przed startem (FR-006e): ćwiczenia, których serie są w % maksa,
     * w kolejności z cyklu, z podpowiedzią obecnego maksa.
     */
    public List<MainLift> mainLifts(String templateId) {
        return mainLifts(draft(templateId));
    }

    /** Główne boje szkicu planu, czyli po zamianach ćwiczeń z kroku „Ćwiczenia” (FR-006g). */
    public List<MainLift> mainLifts(PlanDraft draft) {
        Map<String, MainLift> out = new LinkedHashMap<>();
        for (PlanDraft.DraftWorkout w : draft.workouts()) {
            for (PlanDraft.DraftExercise ex : w.exercises()) {
                if (!out.containsKey(ex.exerciseId()) && ex.progression().usesTrainingMax()) {
                    Double max = plans.findTrainingMax(ex.exerciseId()).map(TrainingMax::weightKg).orElse(null);
                    out.put(ex.exerciseId(), new MainLift(ex.exerciseId(), ex.name(), max));
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    /** Szkic planu do przejrzenia i zmian przed startem (FR-006g). */
    public PlanDraft draft(String templateId) {
        PlanTemplate template = template(templateId);
        Map<String, PlanDraft.DraftWorkout> byId = new LinkedHashMap<>();
        for (CycleSlot slot : template.cycle()) {
            if (slot.isRest() || byId.containsKey(slot.workoutId())) {
                continue;
            }
            Workout w = workout(slot.workoutId());
            List<PlanDraft.DraftExercise> list = new ArrayList<>();
            w.exercises().stream().sorted(java.util.Comparator.comparingInt(WorkoutExercise::position)).forEach(we ->
                    list.add(new PlanDraft.DraftExercise(we.exerciseId(),
                            exercises.findById(we.exerciseId()).map(Exercise::name).orElse("?"),
                            we.restSec(), we.progression())));
            byId.put(w.id(), new PlanDraft.DraftWorkout(w.id(), w.name(), w.description(), list));
        }
        return new PlanDraft(template.id(), template.name(), new ArrayList<>(byId.values()));
    }

    /** Ćwiczenia do zamiany w szkicu: cała biblioteka bez usuniętych, alfabetycznie. */
    public List<Exercise> exerciseLibrary() {
        return exercises.findAll().stream().filter(e -> !e.deleted())
                .sorted(java.util.Comparator.comparing(Exercise::name, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Start planu po wprowadzeniu (FR-006e): zapis maksów głównych bojów, potem rozpisanie kalendarza
     * z ciężarami liczonymi od tych maksów.
     */
    public ActivePlan activate(String templateId, LocalDate startDate, Map<String, Double> trainingMaxes) {
        return activate(draft(templateId), startDate, trainingMaxes);
    }

    /**
     * Start planu ze szkicu (FR-006g). Bez zmian startuje oryginał; ze zmianami najpierw zapisuje się
     * kopia „nazwa (moja)” z nowymi treningami, a oryginał zostaje nietknięty.
     */
    public ActivePlan activate(PlanDraft draft, LocalDate startDate, Map<String, Double> trainingMaxes) {
        List<String> errors = new ArrayList<>();
        Map<String, Double> needed = new LinkedHashMap<>();
        for (MainLift lift : mainLifts(draft)) {
            Double kg = trainingMaxes.get(lift.exerciseId());
            if (kg == null || kg <= 0) {
                errors.add("Podaj maks dla: " + lift.name());
            } else {
                needed.put(lift.exerciseId(), kg);
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        long now = clock.nowMillis();
        needed.forEach((exerciseId, kg) -> {
            String id = plans.findTrainingMax(exerciseId).map(TrainingMax::id).orElseGet(Ids::newId);
            plans.saveTrainingMax(new TrainingMax(id, exerciseId, kg, now, false));
        });
        String templateId = draft.changed() ? saveCopy(draft, now).id() : draft.templateId();
        return activate(templateId, startDate);
    }

    static final String COPY_SUFFIX = " (moja)";

    private PlanTemplate saveCopy(PlanDraft draft, long now) {
        PlanTemplate original = template(draft.templateId());
        Map<String, String> newIds = new HashMap<>();
        for (PlanDraft.DraftWorkout dw : draft.workouts()) {
            if (!dw.changed()) {
                continue;
            }
            List<WorkoutExercise> list = new ArrayList<>();
            int position = 0;
            for (PlanDraft.DraftExercise ex : dw.exercises()) {
                list.add(new WorkoutExercise(Ids.newId(), ex.exerciseId(), position++, ex.restSec(), ex.progression()));
            }
            Workout copy = new Workout(Ids.newId(), dw.name(), dw.description, list, now, false);
            workouts.save(copy);
            newIds.put(dw.workoutId(), copy.id());
        }
        List<CycleSlot> cycle = new ArrayList<>();
        for (CycleSlot slot : original.cycle()) {
            cycle.add(slot.isRest() ? CycleSlot.REST : CycleSlot.workout(newIds.getOrDefault(slot.workoutId(), slot.workoutId())));
        }
        String base = original.name().endsWith(COPY_SUFFIX)
                ? original.name().substring(0, original.name().length() - COPY_SUFFIX.length()) : original.name();
        if (base.length() > 60 - COPY_SUFFIX.length()) {
            base = base.substring(0, 60 - COPY_SUFFIX.length());
        }
        PlanTemplate copy = new PlanTemplate(Ids.newId(), base + COPY_SUFFIX, original.description(), cycle,
                original.durationCycles(), original.onEnd(), original.onEndIncrementKg(), false, now, false);
        plans.saveTemplate(copy);
        return copy;
    }

    /** Wybiera plan od daty startu; poprzedni aktywny plan zostaje anulowany. */
    public ActivePlan activate(String templateId, LocalDate startDate) {
        PlanTemplate template = template(templateId);
        long now = clock.nowMillis();
        plans.findActivePlan().ifPresent(p -> plans.saveActivePlan(p.withStatus(ActivePlanStatus.CANCELLED, now)));
        ActivePlan plan = new ActivePlan(Ids.newId(), template.id(), startDate, ActivePlanStatus.ACTIVE, now, false);
        plans.saveActivePlan(plan);
        extendAndMaterialize(plan, template, List.of(), now);
        return plan;
    }

    /**
     * Codzienna obsługa kalendarza (start aplikacji, północ): przesuwa zaległe treningi,
     * dogenerowuje kalendarz i kończy plan typu STOP po ostatnim treningu.
     */
    public void maintain() {
        Optional<ActivePlan> active = plans.findActivePlan();
        if (active.isEmpty()) {
            return;
        }
        ActivePlan plan = active.get();
        PlanTemplate template = template(plan.planTemplateId());
        long now = clock.nowMillis();
        List<ScheduledWorkout> current = schedule.findByActivePlan(plan.id());
        List<ScheduledWorkout> shifted = ScheduleEngine.shiftOverdue(current, clock.today(), now);
        if (!shifted.isEmpty()) {
            schedule.saveScheduled(shifted);
            current = schedule.findByActivePlan(plan.id());
        }
        extendAndMaterialize(plan, template, current, now);
        List<ScheduledWorkout> after = schedule.findByActivePlan(plan.id());
        if (!after.isEmpty() && after.stream().noneMatch(ScheduledWorkout::isPlanned)) {
            ScheduleEngine engine = new ScheduleEngine(template);
            if (!engine.exists(after.get(after.size() - 1).sequence() + 1)) {
                plans.saveActivePlan(plan.withStatus(ActivePlanStatus.FINISHED, now));
            }
        }
    }

    public List<ScheduledWorkout> calendar(LocalDate from, LocalDate to) {
        return plans.findActivePlan()
                .map(p -> schedule.findByActivePlan(p.id()).stream()
                        .filter(s -> !s.date().isBefore(from) && !s.date().isAfter(to)).collect(Collectors.toList()))
                .orElse(List.of());
    }

    /** Najbliższy niewykonany trening (kafelek „Dzisiejszy trening”). */
    public Optional<ScheduledWorkout> nextWorkout() {
        return plans.findActivePlan().flatMap(p ->
                schedule.findByActivePlan(p.id()).stream().filter(ScheduledWorkout::isPlanned).findFirst());
    }

    public List<PlannedSet> plannedSets(String scheduledWorkoutId) {
        return schedule.findPlannedSets(scheduledWorkoutId);
    }

    /** Ręczne przeniesienie treningu; kolejne zachowują odstępy (FR-006c). */
    /** Szczegóły treningu w kalendarzu (GET /scheduled-workouts/{id}). */
    public Optional<ScheduledWorkout> scheduled(String scheduledWorkoutId) {
        return schedule.findScheduled(scheduledWorkoutId);
    }

    public void moveWorkout(String scheduledWorkoutId, LocalDate newDate) {
        ScheduledWorkout target = schedule.findScheduled(scheduledWorkoutId)
                .orElseThrow(() -> new ValidationException("Nie ma takiego treningu w kalendarzu"));
        List<ScheduledWorkout> all = schedule.findByActivePlan(target.activePlanId());
        schedule.saveScheduled(ScheduleEngine.move(all, scheduledWorkoutId, newDate, clock.nowMillis()));
    }

    /** Ręczna poprawka zaplanowanej serii; przeliczenia jej nie nadpisują (FR-006a). */
    public PlannedSet editPlannedSet(String plannedSetId, Integer reps, Double weightKg, Integer rir) {
        PlannedSet set = schedule.findPlannedSet(plannedSetId)
                .orElseThrow(() -> new ValidationException("Nie ma takiej serii"));
        List<String> errors = new ArrayList<>();
        if (reps != null && (reps < 1 || reps > 100)) errors.add("Powtórzenia muszą mieć 1–100");
        if (weightKg != null && weightKg < 0) errors.add("Ciężar nie może być ujemny");
        if (rir != null && (rir < 0 || rir > 5)) errors.add("RIR musi mieć 0–5");
        if (!errors.isEmpty()) throw new ValidationException(errors);
        PlannedSet edited = set.edited(reps, weightKg, rir, clock.nowMillis());
        schedule.savePlannedSets(List.of(edited));
        return edited;
    }

    /** Zmiana maksa treningowego przelicza tylko przyszłe, nieporawiane ręcznie serie. */
    public void setTrainingMax(String exerciseId, double weightKg) {
        if (weightKg <= 0) {
            throw new ValidationException("Maks treningowy musi być > 0");
        }
        long now = clock.nowMillis();
        String id = plans.findTrainingMax(exerciseId).map(TrainingMax::id).orElseGet(Ids::newId);
        plans.saveTrainingMax(new TrainingMax(id, exerciseId, weightKg, now, false));
        plans.findActivePlan().ifPresent(plan -> {
            PlanTemplate template = template(plan.planTemplateId());
            for (ScheduledWorkout s : schedule.findByActivePlan(plan.id())) {
                if (s.isPlanned()) {
                    recompute(s, template, now);
                }
            }
        });
    }

    private void extendAndMaterialize(ActivePlan plan, PlanTemplate template, List<ScheduledWorkout> existing, long now) {
        LocalDate base = clock.today().isAfter(plan.startDate()) ? clock.today() : plan.startDate();
        List<ScheduledWorkout> created = new ScheduleEngine(template)
                .extend(plan.id(), plan.startDate(), existing, base.plusDays(HORIZON_DAYS), now);
        if (created.isEmpty()) {
            return;
        }
        schedule.saveScheduled(created);
        for (ScheduledWorkout s : created) {
            schedule.savePlannedSets(resolve(s, template, now));
        }
    }

    private void recompute(ScheduledWorkout s, PlanTemplate template, long now) {
        Map<String, PlannedSet> existing = new HashMap<>();
        for (PlannedSet p : schedule.findPlannedSets(s.id())) {
            existing.put(p.exerciseOrder() + ":" + p.setNumber(), p);
        }
        List<PlannedSet> updated = new ArrayList<>();
        for (PlannedSet fresh : resolve(s, template, now)) {
            PlannedSet old = existing.get(fresh.exerciseOrder() + ":" + fresh.setNumber());
            if (old == null) {
                updated.add(fresh);
            } else if (!old.manuallyEdited()) {
                updated.add(new PlannedSet(old.id(), fresh.scheduledWorkoutId(), fresh.exerciseId(),
                        fresh.exerciseOrder(), fresh.setNumber(), fresh.reps(), fresh.durationSec(), fresh.weightKg(),
                        fresh.rir(), fresh.amrap(), false, now, false));
            }
        }
        schedule.savePlannedSets(updated);
    }

    private List<PlannedSet> resolve(ScheduledWorkout s, PlanTemplate template, long now) {
        Workout workout = workout(s.workoutId());
        double roundOffset = (s.round() - 1) * template.incrementPerRoundKg();
        List<PlannedSet> out = new ArrayList<>();
        for (WorkoutExercise we : workout.exercises()) {
            Double max = plans.findTrainingMax(we.exerciseId()).map(TrainingMax::weightKg).orElse(null);
            List<SetSpec> specs = progression.resolve(we.progression(), s.sessionIndex(), roundOffset, max);
            int setNumber = 1;
            for (SetSpec spec : specs) {
                out.add(new PlannedSet(Ids.newId(), s.id(), we.exerciseId(), we.position(), setNumber++, spec.reps(),
                        spec.durationSec(), spec.weightKg(), spec.rir(), spec.amrap(), false, now, false));
            }
        }
        return out;
    }

    private PlanTemplate template(String id) {
        return plans.findTemplate(id).orElseThrow(() -> new ValidationException("Nie ma takiego planu"));
    }

    private Workout workout(String id) {
        return workouts.findById(id).orElseThrow(() -> new ValidationException("Nie ma takiego treningu"));
    }

    /** Szablony do wyboru (wbudowane najpierw). */
    public List<PlanTemplate> templates() {
        return plans.findAllTemplates().stream().filter(t -> !t.deleted())
                .sorted(java.util.Comparator.comparing((PlanTemplate t) -> !t.builtIn()).thenComparing(PlanTemplate::name))
                .collect(Collectors.toList());
    }

    public Optional<ActivePlan> activePlan() {
        return plans.findActivePlan();
    }

    public Optional<PlanTemplate> findTemplate(String id) {
        return plans.findTemplate(id);
    }

    /** Pomocniczo dla UI: trening z biblioteki po id. */
    public Optional<Workout> findWorkout(String id) {
        return workouts.findById(id);
    }

    /** Pomocniczo dla UI: ćwiczenie po id. */
    public Optional<Exercise> exercise(String id) {
        return exercises.findById(id);
    }
}
