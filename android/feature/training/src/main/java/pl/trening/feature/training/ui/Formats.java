package pl.trening.feature.training.ui;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import pl.trening.domain.training.model.ExerciseType;

/** Zapis serii po polsku, np. „6 × 102,5 kg · RIR 2”, „60 s”. Na razie zawsze kg (jednostki: T018). */
public final class Formats {
    private static final Locale PL = new Locale("pl", "PL");

    private Formats() {}

    public static String kg(Double kg) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(PL)).format(kg == null ? 0 : kg);
    }

    public static String set(ExerciseType type, Integer reps, Double weightKg, Integer durationSec, Integer rir) {
        StringBuilder b = new StringBuilder();
        if (type == ExerciseType.TIME) {
            b.append(durationSec == null ? "?" : durationSec).append(" s");
        } else {
            b.append(reps == null ? "?" : reps);
            if (weightKg != null && (type == ExerciseType.WEIGHT || weightKg > 0)) {
                b.append(" × ").append(kg(weightKg)).append(" kg");
            } else if (type == ExerciseType.WEIGHT) {
                b.append(" × ? kg");
            } else {
                b.append(" powt.");
            }
        }
        if (rir != null) {
            b.append(" · RIR ").append(rir);
        }
        return b.toString();
    }

    public static String duration(long millis) {
        long min = millis / 60_000;
        return min >= 60 ? String.format(PL, "%d h %02d min", min / 60, min % 60) : min + " min";
    }

    /** Liczba z pola tekstowego; przecinek albo kropka. Puste = null. */
    public static Double parseDouble(CharSequence text) {
        String t = text == null ? "" : text.toString().trim().replace(',', '.');
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Integer parseInt(CharSequence text) {
        Double d = parseDouble(text);
        return d == null ? null : (int) Math.round(d);
    }
}
