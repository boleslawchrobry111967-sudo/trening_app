package pl.trening.domain.training.usecase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.plan.SetsNotation;

/**
 * Robocza kopia planu do przejrzenia przed startem (FR-006g): treningi z ćwiczeniami, które można zamienić,
 * usunąć albo zmienić im serie. Oryginalny szablon zostaje bez zmian; plan ze zmianami zapisuje się jako kopia
 * w {@link PlanService#activate(PlanDraft, java.time.LocalDate, java.util.Map)}.
 */
public final class PlanDraft {

    private final String templateId;
    private final String templateName;
    private final List<DraftWorkout> workouts;

    PlanDraft(String templateId, String templateName, List<DraftWorkout> workouts) {
        this.templateId = templateId;
        this.templateName = templateName;
        this.workouts = List.copyOf(workouts);
    }

    public String templateId() {
        return templateId;
    }

    public String templateName() {
        return templateName;
    }

    public List<DraftWorkout> workouts() {
        return workouts;
    }

    public boolean changed() {
        return workouts.stream().anyMatch(w -> w.changed);
    }

    public DraftExercise exercise(int workout, int exercise) {
        return workouts.get(workout).exercises.get(exercise);
    }

    /** Zamienia ćwiczenie na inne z biblioteki; serie i progresja zostają. Zwraca id poprzedniego ćwiczenia. */
    public String replaceExercise(int workout, int exercise, Exercise replacement) {
        DraftExercise ex = exercise(workout, exercise);
        String previous = ex.exerciseId;
        if (!previous.equals(replacement.id())) {
            ex.exerciseId = replacement.id();
            ex.name = replacement.name();
            workouts.get(workout).changed = true;
        }
        return previous;
    }

    public void removeExercise(int workout, int exercise) {
        DraftWorkout w = workouts.get(workout);
        if (w.exercises.size() <= 1) {
            throw new ValidationException("Trening musi mieć co najmniej jedno ćwiczenie");
        }
        w.exercises.remove(exercise);
        w.changed = true;
    }

    /** Sesje progresji w krótkim zapisie, po jednej na linię (np. tydzień 1, 2…). */
    public List<String> sessionLines(int workout, int exercise) {
        List<String> out = new ArrayList<>();
        for (SessionSpec s : sessions(exercise(workout, exercise).progression)) {
            out.add(SetsNotation.format(s));
        }
        return out;
    }

    /** Ustawia sesje z krótkiego zapisu; puste linie są pomijane. Progresja liniowa ma jedną sesję startową. */
    public void setSessions(int workout, int exercise, List<String> lines) {
        DraftExercise ex = exercise(workout, exercise);
        List<SessionSpec> sessions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int n = 0;
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            n++;
            try {
                sessions.add(SetsNotation.parse(line));
            } catch (ValidationException e) {
                for (String err : e.errors()) {
                    errors.add("Sesja " + n + ": " + err);
                }
            }
        }
        if (errors.isEmpty() && sessions.isEmpty()) {
            errors.add("Podaj co najmniej jedną sesję, np. 3×5 @80%");
        }
        if (errors.isEmpty() && ex.progression instanceof Progression.Linear && sessions.size() > 1) {
            errors.add("Progresja liniowa ma jedną sesję startową; ciężar rośnie sam");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Progression updated;
        if (ex.progression instanceof Progression.Linear l) {
            updated = new Progression.Linear(sessions.get(0), l.incrementKg(), l.everySessions());
        } else if (ex.progression instanceof Progression.Percent p) {
            updated = new Progression.Percent(sessions, p.roundingKg());
        } else {
            updated = new Progression.Table(sessions);
        }
        if (!updated.equals(ex.progression)) {
            ex.progression = updated;
            workouts.get(workout).changed = true;
        }
    }

    /** Opis serii do listy: jedna sesja w linii, kilka sesji numerowanych, przy liniowej przyrost. */
    public String summary(int workout, int exercise) {
        DraftExercise ex = exercise(workout, exercise);
        List<String> lines = sessionLines(workout, exercise);
        String text;
        if (lines.size() == 1) {
            text = lines.get(0);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                if (i > 0) sb.append('\n');
                sb.append(i + 1).append(". ").append(lines.get(i));
            }
            text = sb.toString();
        }
        if (ex.progression instanceof Progression.Linear l) {
            String inc = l.incrementKg() == Math.rint(l.incrementKg())
                    ? String.valueOf((long) l.incrementKg()) : String.valueOf(l.incrementKg()).replace('.', ',');
            text += "  (+" + inc + " kg co " + Math.max(1, l.everySessions()) + " sesję)";
        }
        return text;
    }

    static List<SessionSpec> sessions(Progression p) {
        if (p instanceof Progression.Table t) return t.sessions();
        if (p instanceof Progression.Percent pc) return pc.sessions();
        if (p instanceof Progression.Linear l) return List.of(l.start());
        return Collections.emptyList();
    }

    /** Trening planu w szkicu (każdy trening raz, w kolejności z cyklu). */
    public static final class DraftWorkout {
        final String workoutId;
        final String name;
        final String description;
        final List<DraftExercise> exercises;
        boolean changed;

        DraftWorkout(String workoutId, String name, String description, List<DraftExercise> exercises) {
            this.workoutId = workoutId;
            this.name = name;
            this.description = description;
            this.exercises = new ArrayList<>(exercises);
        }

        public String workoutId() { return workoutId; }

        public String name() { return name; }

        public List<DraftExercise> exercises() { return Collections.unmodifiableList(exercises); }

        public boolean changed() { return changed; }
    }

    /** Ćwiczenie w szkicu planu. */
    public static final class DraftExercise {
        String exerciseId;
        String name;
        final int restSec;
        Progression progression;

        DraftExercise(String exerciseId, String name, int restSec, Progression progression) {
            this.exerciseId = exerciseId;
            this.name = name;
            this.restSec = restSec;
            this.progression = progression;
        }

        public String exerciseId() { return exerciseId; }

        public String name() { return name; }

        public int restSec() { return restSec; }

        public Progression progression() { return progression; }
    }
}
