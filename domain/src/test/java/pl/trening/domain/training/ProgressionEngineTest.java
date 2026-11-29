package pl.trening.domain.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;
import pl.trening.domain.training.progression.ProgressionEngine;

class ProgressionEngineTest {

    private final ProgressionEngine engine = new ProgressionEngine();

    private static SessionSpec one(int reps, double kg) {
        return new SessionSpec(List.of(SetSpec.reps(reps, kg, 2)));
    }

    /** Przykład Bolesława: A1 6×100, A2 4×105, A3 2×110, A4 5×105, A5 3×110, A6 2×115. */
    private final Progression.Table bolek = new Progression.Table(List.of(
            one(6, 100), one(4, 105), one(2, 110), one(5, 105), one(3, 110), one(2, 115)));

    @Test
    void tableGivesSessionBySession() {
        assertEquals(6, engine.resolve(bolek, 1, 0, null).get(0).reps());
        assertEquals(100.0, engine.resolve(bolek, 1, 0, null).get(0).weightKg());
        assertEquals(2, engine.resolve(bolek, 3, 0, null).get(0).reps());
        assertEquals(110.0, engine.resolve(bolek, 3, 0, null).get(0).weightKg());
        assertEquals(105.0, engine.resolve(bolek, 4, 0, null).get(0).weightKg(), "falowanie: A4 lżej niż A3");
        assertEquals(115.0, engine.resolve(bolek, 6, 0, null).get(0).weightKg());
    }

    @Test
    void tableWrapsAroundAndAddsRoundIncrement() {
        assertEquals(100.0, engine.resolve(bolek, 7, 0, null).get(0).weightKg());
        assertEquals(102.5, engine.resolve(bolek, 1, 2.5, null).get(0).weightKg());
    }

    @Test
    void linearAddsIncrementEveryNSessions() {
        Progression.Linear everySession = new Progression.Linear(one(5, 60), 2.5, 1);
        assertEquals(60.0, engine.resolve(everySession, 1, 0, null).get(0).weightKg());
        assertEquals(62.5, engine.resolve(everySession, 2, 0, null).get(0).weightKg());
        assertEquals(70.0, engine.resolve(everySession, 5, 0, null).get(0).weightKg());

        Progression.Linear everySecond = new Progression.Linear(one(5, 60), 5, 2);
        assertEquals(60.0, engine.resolve(everySecond, 2, 0, null).get(0).weightKg());
        assertEquals(65.0, engine.resolve(everySecond, 3, 0, null).get(0).weightKg());
    }

    @Test
    void percentUsesTrainingMaxAndRounding() {
        Progression.Percent wave = new Progression.Percent(List.of(
                new SessionSpec(List.of(SetSpec.percent(5, 65, false), SetSpec.percent(5, 75, false),
                        SetSpec.percent(5, 85, true)))), 2.5);
        List<SetSpec> sets = engine.resolve(wave, 1, 0, 101.0);
        assertEquals(65.0, sets.get(0).weightKg(), "65% z 101 = 65,65 → 65");
        assertEquals(75.0, sets.get(1).weightKg(), "75,75 → 75");
        assertEquals(85.0, sets.get(2).weightKg(), "85,85 → 85");
        assertEquals(true, sets.get(2).amrap());
        assertNull(sets.get(2).percent());
    }

    @Test
    void tableAndLinearCanUsePercentOfMax() {
        Progression table = new Progression.Table(List.of(
                new SessionSpec(List.of(new SetSpec(6, null, null, 83.0, 2, false))),
                new SessionSpec(List.of(new SetSpec(4, null, null, 87.5, 1, false)))));
        assertEquals(100.0, engine.resolve(table, 1, 0, 120.0).get(0).weightKg(), "83% × 120 = 99,6 → 100");
        assertEquals(105.0, engine.resolve(table, 2, 0, 120.0).get(0).weightKg());
        assertEquals(107.5, engine.resolve(table, 2, 2.5, 120.0).get(0).weightKg(), "+2,5 kg w kolejnej rundzie");

        Progression linear = new Progression.Linear(
                new SessionSpec(List.of(new SetSpec(5, null, null, 75.0, null, false))), 2.5, 1);
        assertEquals(75.0, engine.resolve(linear, 1, 0, 100.0).get(0).weightKg());
        assertEquals(80.0, engine.resolve(linear, 3, 0, 100.0).get(0).weightKg());
        assertThrows(ValidationException.class, () -> engine.resolve(linear, 1, 0, null));
    }

    @Test
    void percentWithoutTrainingMaxFails() {
        Progression.Percent wave = new Progression.Percent(List.of(
                new SessionSpec(List.of(SetSpec.percent(5, 65, false)))), 2.5);
        assertThrows(ValidationException.class, () -> engine.resolve(wave, 1, 0, null));
    }

    @Test
    void bodyweightSetsKeepNoWeight() {
        Progression.Table pullUps = new Progression.Table(List.of(
                new SessionSpec(List.of(new SetSpec(8, null, null, null, 2, false)))));
        assertNull(engine.resolve(pullUps, 1, 2.5, null).get(0).weightKg());
    }

    @Test
    void eachSetCanDiffer() {
        Progression.Table pyramid = new Progression.Table(List.of(new SessionSpec(List.of(
                SetSpec.reps(10, 60, 4), SetSpec.reps(5, 80, 2), SetSpec.reps(3, 90, 1)))));
        List<SetSpec> sets = engine.resolve(pyramid, 1, 0, null);
        assertEquals(List.of(60.0, 80.0, 90.0), sets.stream().map(SetSpec::weightKg).toList());
    }
}
