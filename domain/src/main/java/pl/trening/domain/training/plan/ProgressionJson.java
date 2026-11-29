package pl.trening.domain.training.plan;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Progression;

/**
 * Zapis progresji do JSON i odczyt (data-model.md: WorkoutExercise.progression). Ta sama struktura
 * co sekcja „progression” w contracts/plan-template-format.md; używana przez bazę Room i przyszły serwer.
 */
public final class ProgressionJson {
    private static final Gson GSON = new Gson();

    private ProgressionJson() {}

    public static String encode(Progression progression) {
        return GSON.toJson(PlanTemplateWriter.progression(progression));
    }

    public static Progression decode(String json) {
        JsonObject wrapper = new JsonObject();
        try {
            wrapper.add("progression", JsonParser.parseString(json));
        } catch (RuntimeException e) {
            throw new ValidationException("Niepoprawny JSON progresji");
        }
        List<String> errors = new ArrayList<>();
        Progression p = new PlanTemplateParser(key -> Optional.empty(), 0L).parseProgression("", wrapper, errors);
        if (!errors.isEmpty() || p == null) {
            throw new ValidationException(errors.isEmpty() ? List.of("Niepoprawna progresja") : errors);
        }
        return p;
    }
}
