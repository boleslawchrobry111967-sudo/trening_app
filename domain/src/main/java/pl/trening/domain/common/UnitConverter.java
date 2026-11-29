package pl.trening.domain.common;

/** Ciężar zapisywany zawsze w kg, przeliczany tylko do wyświetlania (research.md, punkt 10). */
public final class UnitConverter {
    public static final double KG_PER_LB = 0.45359237;

    private UnitConverter() {}

    public static double toDisplay(double kg, WeightUnit unit) {
        return unit == WeightUnit.KG ? kg : kg / KG_PER_LB;
    }

    public static double fromDisplay(double value, WeightUnit unit) {
        return unit == WeightUnit.KG ? value : value * KG_PER_LB;
    }
}
