package pl.trening.domain.training.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;

class ProgressionJsonTest {

    @Test
    void tableRoundTrip() {
        Progression p = new Progression.Table(List.of(
                new SessionSpec(List.of(SetSpec.reps(6, 100, 2), SetSpec.reps(6, 100, 1))),
                new SessionSpec(List.of(new SetSpec(null, 60, null, null, null, false)))));
        assertEquals(p, ProgressionJson.decode(ProgressionJson.encode(p)));
    }

    @Test
    void linearAndPercentRoundTrip() {
        Progression linear = new Progression.Linear(
                new SessionSpec(List.of(SetSpec.reps(5, 60, null))), 2.5, 2);
        Progression percent = new Progression.Percent(List.of(
                new SessionSpec(List.of(SetSpec.percent(5, 65, false), SetSpec.percent(5, 85, true)))), 2.5);
        assertEquals(linear, ProgressionJson.decode(ProgressionJson.encode(linear)));
        assertEquals(percent, ProgressionJson.decode(ProgressionJson.encode(percent)));
    }

    @Test
    void brokenJsonIsRejected() {
        assertThrows(ValidationException.class, () -> ProgressionJson.decode("{\"type\":\"TABLE\"}"));
        assertThrows(ValidationException.class, () -> ProgressionJson.decode("nie json"));
    }
}
