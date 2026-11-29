package pl.trening.domain.training.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.support.InMemoryRepositories;
import pl.trening.domain.training.builtin.BuiltInCatalog;
import pl.trening.domain.training.model.OnEndAction;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.Workout;

class PlanTemplateParserTest {

    private final InMemoryRepositories repos = new InMemoryRepositories().withBuiltInExercises();
    private final PlanTemplateParser parser = new PlanTemplateParser(repos.exercises::findByKeyOrName, 5);

    private static String minimal(String cycle, String extra) {
        return """
                {"format":"trening-plan","formatVersion":1,"name":"Test","cycle":%s,%s
                 "workouts":{"A":{"name":"A","exercises":[{"exercise":"bench-press",
                   "progression":{"type":"TABLE","sessions":[{"sets":[{"reps":5,"weightKg":100}]}]}}]}}}
                """.formatted(cycle, extra);
    }

    @Test
    void builtInTemplatesParse() {
        for (String json : BuiltInCatalog.planTemplatesJson()) {
            ParsedPlan plan = parser.parse(json, true);
            assertTrue(plan.template().builtIn());
            assertFalse(plan.workouts().isEmpty());
            assertTrue(plan.newExercises().isEmpty(), "wbudowane szablony używają tylko wbudowanych ćwiczeń: "
                    + plan.newExercises());
        }
    }

    @Test
    void pushPullMatchesBoleslawExample() {
        ParsedPlan plan = parser.parse(BuiltInCatalog.planTemplatesJson().get(0), true);
        assertEquals("Push Pull", plan.template().name());
        assertEquals(5, plan.template().cycle().size());
        assertEquals(OnEndAction.REPEAT_WITH_INCREMENT, plan.template().onEnd());
        Workout a = plan.workouts().get(0);
        Progression.Table bench = (Progression.Table) a.exercises().get(0).progression();
        assertEquals(6, bench.sessions().size());
        assertEquals(3, bench.sessions().get(0).sets().size(), "repeatSets rozwinięte do 3 serii");
        assertEquals(88.0, bench.sessions().get(2).sets().get(0).percent(), "A3 = 88% maksa (110 kg przy 125)");
        assertEquals(125.0, plan.trainingMaxes().values().iterator().next(), "podpowiedź maksa wyciskania");
    }

    @Test
    void unknownExerciseBecomesCustom() {
        String json = minimal("[\"A\"]", "").replace("bench-press", "Wyciskanie na maszynie Smitha");
        ParsedPlan plan = parser.parse(json, false);
        assertEquals(1, plan.newExercises().size());
        assertTrue(plan.newExercises().get(0).custom());
    }

    @Test
    void exerciseMatchedByPolishName() {
        String json = minimal("[\"A\"]", "").replace("bench-press", "wyciskanie sztangi leżąc");
        assertTrue(parser.parse(json, false).newExercises().isEmpty());
    }

    @Test
    void newerFormatVersionIsRejected() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> parser.parse(minimal("[\"A\"]", "").replace("\"formatVersion\":1", "\"formatVersion\":2"), false));
        assertTrue(e.getMessage().contains("nowszej wersji"));
    }

    @Test
    void brokenJsonIsRejected() {
        assertThrows(ValidationException.class, () -> parser.parse("{ to nie json", false));
        assertThrows(ValidationException.class, () -> parser.parse("[]", false));
        assertThrows(ValidationException.class, () -> parser.parse("{\"format\":\"inny\"}", false));
    }

    @Test
    void cycleMustReferenceWorkouts() {
        assertThrows(ValidationException.class, () -> parser.parse(minimal("[\"A\",\"X\"]", ""), false));
        assertThrows(ValidationException.class, () -> parser.parse(minimal("[\"REST\"]", ""), false));
        assertThrows(ValidationException.class, () -> parser.parse(minimal("[]", ""), false));
    }

    @Test
    void setMustHaveRepsOrDurationAndOnlyOneLoad() {
        assertThrows(ValidationException.class, () -> parser.parse(
                minimal("[\"A\"]", "").replace("\"reps\":5,", ""), false));
        assertThrows(ValidationException.class, () -> parser.parse(
                minimal("[\"A\"]", "").replace("\"weightKg\":100", "\"weightKg\":100,\"percent\":80"), false));
    }

    @Test
    void percentAllowedInEveryTypeAndMaxIsOnlyAHint() {
        String table = minimal("[\"A\"]", "").replace("\"weightKg\":100", "\"percent\":80");
        assertTrue(parser.parse(table, false).trainingMaxes().isEmpty(), "maks poda użytkownik przy starcie");
        String withMax = table.replace("\"cycle\"", "\"trainingMaxes\":{\"bench-press\":100},\"cycle\"");
        assertEquals(1, parser.parse(withMax, false).trainingMaxes().size());
        assertThrows(ValidationException.class, () -> parser.parse(
                table.replace("\"percent\":80", "\"percent\":180"), false));
    }

    @Test
    void repeatWithIncrementNeedsIncrement() {
        assertThrows(ValidationException.class, () -> parser.parse(
                minimal("[\"A\"]", "\"onEnd\":{\"action\":\"REPEAT_WITH_INCREMENT\"},"), false));
    }

    @Test
    void writeThenParseRoundTrip() {
        ParsedPlan plan = parser.parse(BuiltInCatalog.planTemplatesJson().get(2), true);
        Map<String, Workout> byId = plan.workouts().stream().collect(Collectors.toMap(Workout::id, Function.identity()));
        String json = new PlanTemplateWriter().write(plan.template(), byId,
                id -> repos.exercises.findById(id).map(e -> e.key()).orElse(id), plan.trainingMaxes());
        ParsedPlan again = parser.parse(json, false);
        assertEquals(plan.template().cycle().size(), again.template().cycle().size());
        assertEquals(plan.template().durationCycles(), again.template().durationCycles());
        assertEquals(plan.workouts().size(), again.workouts().size());
        assertEquals(plan.trainingMaxes().values().stream().sorted().toList(),
                again.trainingMaxes().values().stream().sorted().toList());
        assertTrue(again.newExercises().isEmpty());
    }
}
