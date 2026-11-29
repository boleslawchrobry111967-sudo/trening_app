package pl.trening.domain.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import pl.trening.domain.common.UnitConverter;
import pl.trening.domain.common.WeightUnit;
import pl.trening.domain.training.stats.OneRepMax;

class WorkoutStatsTest {

    @Test
    void epleyOneRepMax() {
        assertEquals(100.0, OneRepMax.epley(100.0, 1));
        assertEquals(116.666, OneRepMax.epley(100.0, 5), 0.001);
        assertNull(OneRepMax.epley(100.0, 13), "poza zakresem 1–12");
        assertNull(OneRepMax.epley(null, 5));
    }

    @Test
    void unitsRoundTripWithoutLoss() {
        double kg = 102.5;
        double lb = UnitConverter.toDisplay(kg, WeightUnit.LB);
        assertEquals(225.97, lb, 0.01);
        assertEquals(kg, UnitConverter.fromDisplay(lb, WeightUnit.LB), 1e-9);
    }
}
