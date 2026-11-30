package pl.trening.domain.training.builtin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import pl.trening.domain.training.model.Equipment;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.ExerciseType;
import pl.trening.domain.training.model.MuscleGroup;

/**
 * Wbudowane dane: biblioteka ćwiczeń ze stałymi UUID i szablony planów (Push Pull, 5x5, 5/3/1).
 * Leżą w zasobach modułu domain, więc działają tak samo na PC, na Androidzie i na serwerze.
 */
public final class BuiltInCatalog {
    /**
     * Wersja wbudowanych szablonów. Zwiększ przy każdej zmianie plików plan_*.json, żeby zainstalowana
     * aplikacja podmieniła stare szablony (2: główne boje w % maksa, FR-006e; 3: plan 6-4-2-5-3-1; 4: 6-4-2-5-3-1 o 5 pkt proc. niżej).
     */
    public static final int PLAN_VERSION = 4;

    public static final List<String> PLAN_RESOURCES = List.of("plan_push_pull.json", "plan_5x5.json", "plan_531.json",
            "plan_642531.json");
    private static final String BASE = "/pl/trening/domain/builtin/";

    private BuiltInCatalog() {}

    public static List<Exercise> exercises() {
        JsonArray arr = JsonParser.parseString(read("exercises.json")).getAsJsonArray();
        List<Exercise> out = new ArrayList<>();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            out.add(new Exercise(o.get("id").getAsString(), o.get("key").getAsString(), o.get("name").getAsString(),
                    MuscleGroup.valueOf(o.get("muscleGroup").getAsString()),
                    Equipment.valueOf(o.get("equipment").getAsString()),
                    ExerciseType.valueOf(o.get("type").getAsString()), false, 0L, false));
        }
        return out;
    }

    public static List<String> planTemplatesJson() {
        return PLAN_RESOURCES.stream().map(BuiltInCatalog::read).collect(Collectors.toList());
    }

    static String read(String name) {
        try (InputStream in = BuiltInCatalog.class.getResourceAsStream(BASE + name)) {
            if (in == null) {
                throw new IllegalStateException("Brak zasobu " + name);
            }
            // bez InputStream.readAllBytes(): na Androidzie dopiero od API 33
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
