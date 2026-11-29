package pl.trening.domain.training.plan;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.model.WorkoutExercise;

/** Zapisuje szablon planu do JSON w formacie z contracts/plan-template-format.md. */
public final class PlanTemplateWriter {

    /**
     * @param exerciseKey   id ćwiczenia → klucz wbudowany albo nazwa
     * @param trainingMaxes id ćwiczenia → maks treningowy w kg
     */
    public String write(PlanTemplate template, Map<String, Workout> workoutsById, Function<String, String> exerciseKey,
                        Map<String, Double> trainingMaxes) {
        JsonObject root = new JsonObject();
        root.addProperty("format", PlanTemplateFormat.FORMAT);
        root.addProperty("formatVersion", PlanTemplateFormat.VERSION);
        root.addProperty("name", template.name());
        if (template.description() != null) {
            root.addProperty("description", template.description());
        }
        if (!trainingMaxes.isEmpty()) {
            JsonObject maxes = new JsonObject();
            trainingMaxes.forEach((id, kg) -> maxes.addProperty(exerciseKey.apply(id), kg));
            root.add("trainingMaxes", maxes);
        }

        Map<String, String> keyByWorkoutId = new LinkedHashMap<>();
        JsonArray cycle = new JsonArray();
        for (CycleSlot slot : template.cycle()) {
            if (slot.isRest()) {
                cycle.add(PlanTemplateFormat.REST);
            } else {
                String key = keyByWorkoutId.computeIfAbsent(slot.workoutId(),
                        id -> String.valueOf((char) ('A' + keyByWorkoutId.size())));
                cycle.add(key);
            }
        }
        root.add("cycle", cycle);
        if (template.durationCycles() != null) {
            root.addProperty("durationCycles", template.durationCycles());
        }
        JsonObject onEnd = new JsonObject();
        onEnd.addProperty("action", template.onEnd().name());
        if (template.onEndIncrementKg() != null) {
            onEnd.addProperty("incrementKg", template.onEndIncrementKg());
        }
        root.add("onEnd", onEnd);

        JsonObject workouts = new JsonObject();
        keyByWorkoutId.forEach((id, key) -> {
            Workout workout = workoutsById.get(id);
            JsonObject w = new JsonObject();
            w.addProperty("name", workout.name());
            if (workout.description() != null) {
                w.addProperty("description", workout.description());
            }
            JsonArray exercises = new JsonArray();
            for (WorkoutExercise we : workout.exercises()) {
                JsonObject e = new JsonObject();
                e.addProperty("exercise", exerciseKey.apply(we.exerciseId()));
                e.addProperty("restSec", we.restSec());
                e.add("progression", progression(we.progression()));
                exercises.add(e);
            }
            w.add("exercises", exercises);
            workouts.add(key, w);
        });
        root.add("workouts", workouts);
        return new GsonBuilder().setPrettyPrinting().create().toJson(root);
    }

    private static JsonObject progression(Progression progression) {
        JsonObject p = new JsonObject();
        p.addProperty("type", progression.type().name());
        if (progression instanceof Progression.Table t) {
            p.add("sessions", sessions(t.sessions()));
        } else if (progression instanceof Progression.Linear l) {
            p.add("start", session(l.start()));
            p.addProperty("incrementKg", l.incrementKg());
            p.addProperty("everySessions", l.everySessions());
        } else if (progression instanceof Progression.Percent pc) {
            p.addProperty("roundingKg", pc.roundingKg());
            p.add("sessions", sessions(pc.sessions()));
        }
        return p;
    }

    private static JsonArray sessions(List<SessionSpec> sessions) {
        JsonArray arr = new JsonArray();
        sessions.forEach(s -> arr.add(session(s)));
        return arr;
    }

    private static JsonObject session(SessionSpec session) {
        JsonObject s = new JsonObject();
        JsonArray sets = new JsonArray();
        for (SetSpec set : session.sets()) {
            JsonObject o = new JsonObject();
            if (set.reps() != null) o.addProperty("reps", set.reps());
            if (set.durationSec() != null) o.addProperty("durationSec", set.durationSec());
            if (set.weightKg() != null) o.addProperty("weightKg", set.weightKg());
            if (set.percent() != null) o.addProperty("percent", set.percent());
            if (set.rir() != null) o.addProperty("rir", set.rir());
            if (set.amrap()) o.addProperty("amrap", true);
            sets.add(o);
        }
        s.add("sets", sets);
        return s;
    }
}
