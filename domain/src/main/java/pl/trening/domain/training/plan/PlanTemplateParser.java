package pl.trening.domain.training.plan;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import pl.trening.domain.common.Ids;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.Equipment;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.ExerciseType;
import pl.trening.domain.training.model.MuscleGroup;
import pl.trening.domain.training.model.OnEndAction;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.model.WorkoutExercise;

/**
 * Wczytuje szablon planu z JSON i waliduje go w całości (contracts/plan-template-format.md, sekcja Walidacja).
 * Błąd w dowolnym miejscu odrzuca cały szablon.
 */
public final class PlanTemplateParser {

    private final Function<String, Optional<Exercise>> exerciseLookup;
    private final long now;

    /**
     * @param exerciseLookup wyszukiwanie ćwiczenia w bibliotece po kluczu lub nazwie
     * @param now            znacznik czasu nadawany nowym rekordom
     */
    public PlanTemplateParser(Function<String, Optional<Exercise>> exerciseLookup, long now) {
        this.exerciseLookup = exerciseLookup;
        this.now = now;
    }

    public ParsedPlan parse(String json, boolean builtIn) {
        List<String> errors = new ArrayList<>();
        JsonObject root;
        try {
            JsonElement element = JsonParser.parseString(json);
            if (!element.isJsonObject()) {
                throw new ValidationException("Plik nie jest szablonem planu");
            }
            root = element.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new ValidationException("Plik nie jest poprawnym JSON-em");
        }

        if (!PlanTemplateFormat.FORMAT.equals(string(root, "format"))) {
            throw new ValidationException("Plik nie jest szablonem planu (format)");
        }
        Integer version = integer(root, "formatVersion");
        if (version == null) {
            throw new ValidationException("Brak wersji formatu");
        }
        if (version > PlanTemplateFormat.VERSION) {
            throw new ValidationException("Szablon pochodzi z nowszej wersji aplikacji. Zaktualizuj aplikację.");
        }

        String name = string(root, "name");
        if (name == null || name.trim().isEmpty() || name.length() > 60) {
            errors.add("Nazwa planu musi mieć 1–60 znaków");
        }

        Map<String, Exercise> resolved = new HashMap<>();
        List<Exercise> newExercises = new ArrayList<>();
        Function<String, String> exerciseId = key -> resolved.computeIfAbsent(key.toLowerCase(Locale.ROOT), k ->
                exerciseLookup.apply(key).orElseGet(() -> {
                    Exercise created = new Exercise(Ids.newId(), null, key, MuscleGroup.FULL_BODY, Equipment.OTHER,
                            ExerciseType.WEIGHT, true, now, false);
                    newExercises.add(created);
                    return created;
                })).id();

        // maksy treningowe
        Map<String, Double> trainingMaxes = new LinkedHashMap<>();
        if (root.has("trainingMaxes") && root.get("trainingMaxes").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("trainingMaxes").entrySet()) {
                double kg = number(e.getValue());
                if (kg <= 0) {
                    errors.add("Maks treningowy dla " + e.getKey() + " musi być > 0");
                } else {
                    trainingMaxes.put(exerciseId.apply(e.getKey()), kg);
                }
            }
        }

        // treningi
        Map<String, Workout> workouts = new LinkedHashMap<>();
        JsonObject workoutsJson = root.has("workouts") && root.get("workouts").isJsonObject()
                ? root.getAsJsonObject("workouts") : new JsonObject();
        for (Map.Entry<String, JsonElement> e : workoutsJson.entrySet()) {
            String key = e.getKey();
            if (PlanTemplateFormat.REST.equals(key)) {
                errors.add("Trening nie może mieć klucza REST");
                continue;
            }
            workouts.put(key, parseWorkout(key, e.getValue(), exerciseId, trainingMaxes, errors));
        }

        // cykl
        List<CycleSlot> cycle = new ArrayList<>();
        JsonArray cycleJson = root.has("cycle") && root.get("cycle").isJsonArray() ? root.getAsJsonArray("cycle") : null;
        if (cycleJson == null || cycleJson.isEmpty()) {
            errors.add("Plan musi mieć cykl");
        } else {
            for (JsonElement el : cycleJson) {
                String key = el.isJsonPrimitive() ? el.getAsString() : null;
                if (PlanTemplateFormat.REST.equals(key)) {
                    cycle.add(CycleSlot.REST);
                } else if (key != null && workouts.containsKey(key)) {
                    cycle.add(CycleSlot.workout(workouts.get(key).id()));
                } else {
                    errors.add("Element cyklu „" + key + "” nie jest treningiem ani REST");
                }
            }
            if (cycle.stream().allMatch(CycleSlot::isRest)) {
                errors.add("Cykl musi zawierać co najmniej jeden trening");
            }
        }

        Integer duration = integer(root, "durationCycles");
        if (duration != null && duration < 1) {
            errors.add("durationCycles musi być >= 1");
        }

        OnEndAction onEnd = OnEndAction.STOP;
        Double increment = null;
        if (root.has("onEnd") && root.get("onEnd").isJsonObject()) {
            JsonObject onEndJson = root.getAsJsonObject("onEnd");
            try {
                onEnd = OnEndAction.valueOf(string(onEndJson, "action"));
            } catch (IllegalArgumentException | NullPointerException ex) {
                errors.add("Nieznana akcja po końcu planu");
            }
            if (onEndJson.has("incrementKg")) {
                increment = number(onEndJson.get("incrementKg"));
            }
            if (onEnd == OnEndAction.REPEAT_WITH_INCREMENT && (increment == null || increment <= 0)) {
                errors.add("REPEAT_WITH_INCREMENT wymaga incrementKg > 0");
            }
        } else if (duration == null) {
            onEnd = OnEndAction.REPEAT;
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        PlanTemplate template = new PlanTemplate(Ids.newId(), name, string(root, "description"), cycle, duration,
                onEnd, increment, builtIn, now, false);
        return new ParsedPlan(template, List.copyOf(workouts.values()), newExercises, trainingMaxes);
    }

    private Workout parseWorkout(String key, JsonElement element, Function<String, String> exerciseId,
                                 Map<String, Double> trainingMaxes, List<String> errors) {
        String prefix = "Trening " + key + ": ";
        List<WorkoutExercise> exercises = new ArrayList<>();
        String name = key;
        String description = null;
        if (!element.isJsonObject()) {
            errors.add(prefix + "niepoprawny opis");
        } else {
            JsonObject obj = element.getAsJsonObject();
            name = Optional.ofNullable(string(obj, "name")).orElse(key);
            description = string(obj, "description");
            JsonArray list = obj.has("exercises") && obj.get("exercises").isJsonArray()
                    ? obj.getAsJsonArray("exercises") : new JsonArray();
            if (list.isEmpty()) {
                errors.add(prefix + "brak ćwiczeń");
            }
            int position = 0;
            for (JsonElement exEl : list) {
                if (!exEl.isJsonObject()) {
                    errors.add(prefix + "niepoprawne ćwiczenie");
                    continue;
                }
                JsonObject ex = exEl.getAsJsonObject();
                String exKey = string(ex, "exercise");
                if (exKey == null || exKey.trim().isEmpty()) {
                    errors.add(prefix + "ćwiczenie bez nazwy");
                    continue;
                }
                String id = exerciseId.apply(exKey);
                Integer rest = integer(ex, "restSec");
                int restSec = rest == null ? 90 : rest;
                if (restSec < 0 || restSec > 600) {
                    errors.add(prefix + exKey + ": przerwa musi mieć 0–600 s");
                }
                Progression progression = parseProgression(prefix + exKey + ": ", ex, errors);
                if (progression instanceof Progression.Percent && !trainingMaxes.containsKey(id)) {
                    errors.add(prefix + exKey + ": progresja procentowa wymaga maksa treningowego");
                }
                exercises.add(new WorkoutExercise(Ids.newId(), id, position++, restSec, progression));
            }
        }
        return new Workout(Ids.newId(), name, description, exercises, now, false);
    }

    Progression parseProgression(String prefix, JsonObject exercise, List<String> errors) {
        if (!exercise.has("progression") || !exercise.get("progression").isJsonObject()) {
            errors.add(prefix + "brak progresji");
            return null;
        }
        JsonObject p = exercise.getAsJsonObject("progression");
        String type = string(p, "type");
        if ("TABLE".equals(type)) {
            return new Progression.Table(sessions(prefix, p, false, errors));
        }
        if ("LINEAR".equals(type)) {
            SessionSpec start = p.has("start") ? session(prefix, p.get("start"), false, errors) : null;
            if (start == null) {
                errors.add(prefix + "progresja liniowa wymaga serii startowych");
                start = new SessionSpec(List.of());
            }
            Double inc = p.has("incrementKg") ? number(p.get("incrementKg")) : null;
            if (inc == null) {
                errors.add(prefix + "progresja liniowa wymaga incrementKg");
                inc = 0.0;
            }
            Integer every = integer(p, "everySessions");
            return new Progression.Linear(start, inc, every == null ? 1 : Math.max(1, every));
        }
        if ("PERCENT".equals(type)) {
            Double rounding = p.has("roundingKg") ? number(p.get("roundingKg")) : null;
            return new Progression.Percent(sessions(prefix, p, true, errors), rounding == null ? 2.5 : rounding);
        }
        errors.add(prefix + "nieznany typ progresji „" + type + "”");
        return null;
    }

    private List<SessionSpec> sessions(String prefix, JsonObject p, boolean percent, List<String> errors) {
        List<SessionSpec> out = new ArrayList<>();
        JsonArray arr = p.has("sessions") && p.get("sessions").isJsonArray() ? p.getAsJsonArray("sessions") : null;
        if (arr == null || arr.isEmpty()) {
            errors.add(prefix + "progresja wymaga co najmniej jednej sesji");
            return out;
        }
        for (JsonElement s : arr) {
            SessionSpec session = session(prefix, s, percent, errors);
            if (session != null) {
                out.add(session);
            }
        }
        return out;
    }

    private SessionSpec session(String prefix, JsonElement element, boolean percent, List<String> errors) {
        if (!element.isJsonObject()) {
            errors.add(prefix + "niepoprawna sesja");
            return null;
        }
        JsonObject obj = element.getAsJsonObject();
        JsonArray sets = obj.has("sets") && obj.get("sets").isJsonArray() ? obj.getAsJsonArray("sets") : null;
        if (sets == null || sets.isEmpty()) {
            errors.add(prefix + "sesja bez serii");
            return null;
        }
        List<SetSpec> list = new ArrayList<>();
        for (JsonElement setEl : sets) {
            SetSpec set = set(prefix, setEl, percent, errors);
            if (set != null) {
                list.add(set);
            }
        }
        Integer repeat = integer(obj, "repeatSets");
        int times = repeat == null ? 1 : repeat;
        if (times < 1 || times > 20) {
            errors.add(prefix + "repeatSets musi mieć 1–20");
            times = 1;
        }
        List<SetSpec> expanded = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            expanded.addAll(list);
        }
        return new SessionSpec(expanded);
    }

    private SetSpec set(String prefix, JsonElement element, boolean percentAllowed, List<String> errors) {
        if (!element.isJsonObject()) {
            errors.add(prefix + "niepoprawna seria");
            return null;
        }
        JsonObject s = element.getAsJsonObject();
        Integer reps = integer(s, "reps");
        Integer duration = integer(s, "durationSec");
        Double weight = s.has("weightKg") ? number(s.get("weightKg")) : null;
        Double percent = s.has("percent") ? number(s.get("percent")) : null;
        Integer rir = integer(s, "rir");
        boolean amrap = s.has("amrap") && s.get("amrap").getAsBoolean();
        if ((reps == null) == (duration == null)) {
            errors.add(prefix + "seria musi mieć reps albo durationSec");
        }
        if (reps != null && (reps < 1 || reps > 100)) {
            errors.add(prefix + "powtórzenia muszą mieć 1–100");
        }
        if (duration != null && duration <= 0) {
            errors.add(prefix + "czas musi być > 0");
        }
        if (weight != null && percent != null) {
            errors.add(prefix + "seria może mieć weightKg albo percent, nie oba");
        }
        if (weight != null && weight < 0) {
            errors.add(prefix + "ciężar nie może być ujemny");
        }
        if (percent != null && !percentAllowed) {
            errors.add(prefix + "percent dozwolony tylko w progresji PERCENT");
        }
        if (percent != null && (percent <= 0 || percent > 150)) {
            errors.add(prefix + "procent musi mieć 0–150");
        }
        if (rir != null && (rir < 0 || rir > 5)) {
            errors.add(prefix + "RIR musi mieć 0–5");
        }
        return new SetSpec(reps, duration, weight, percent, rir, amrap);
    }

    private static String string(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        return el == null || el.isJsonNull() || !el.isJsonPrimitive() ? null : el.getAsString();
    }

    private static Integer integer(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        if (el == null || el.isJsonNull()) {
            return null;
        }
        try {
            return el.getAsInt();
        } catch (RuntimeException e) {
            throw new ValidationException("Pole " + key + " musi być liczbą całkowitą");
        }
    }

    private static double number(JsonElement el) {
        try {
            return el.getAsDouble();
        } catch (RuntimeException e) {
            throw new ValidationException("Oczekiwano liczby, a jest: " + el);
        }
    }
}
