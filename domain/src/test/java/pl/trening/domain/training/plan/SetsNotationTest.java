package pl.trening.domain.training.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;

class SetsNotationTest {

    @Test
    void parsesGroupsWithPercentKgRirAndAmrap() {
        SessionSpec s = SetsNotation.parse("3×5 @80% RIR2, 1x8+ @62,5kg; 2*30s");
        assertEquals(6, s.sets().size());
        assertEquals(new SetSpec(5, null, null, 80.0, 2, false), s.sets().get(0));
        assertEquals(new SetSpec(8, null, 62.5, null, null, true), s.sets().get(3));
        assertEquals(30, s.sets().get(5).durationSec());
        assertNull(s.sets().get(5).reps());
    }

    @Test
    void loadWithoutAtAndPlainReps() {
        SessionSpec s = SetsNotation.parse("6 85%, 3x10");
        assertEquals(85.0, s.sets().get(0).percent());
        assertEquals(10, s.sets().get(3).reps());
        assertNull(s.sets().get(3).weightKg());
    }

    @Test
    void formatGroupsEqualSetsAndRoundTrips() {
        SessionSpec s = new SessionSpec(List.of(new SetSpec(2, null, null, 90.0, 0, false),
                new SetSpec(8, null, null, 72.0, 2, false), new SetSpec(8, null, null, 72.0, 2, false),
                new SetSpec(10, null, 62.5, null, null, true)));
        String text = SetsNotation.format(s);
        assertEquals("1×2 @90% RIR0, 2×8 @72% RIR2, 1×10+ @62,5kg", text);
        assertEquals(s, SetsNotation.parse(text));
    }

    @Test
    void rejectsNonsenseWithPolishMessage() {
        ValidationException e = assertThrows(ValidationException.class, () -> SetsNotation.parse("pięć razy"));
        assertTrue(e.getMessage().contains("Nie rozumiem"));
        assertThrows(ValidationException.class, () -> SetsNotation.parse("3×5 @180%"));
        assertThrows(ValidationException.class, () -> SetsNotation.parse("30×5"));
        assertThrows(ValidationException.class, () -> SetsNotation.parse("  "));
    }
}
