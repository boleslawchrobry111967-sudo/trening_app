package pl.trening.domain.training.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;

/**
 * Krótki zapis serii jednej sesji do edycji na telefonie (FR-006g), np. {@code 3×5 @80% RIR2, 1×8 @64%}.
 * Grupa: {@code [serie×]powtórzenia[+] [@ciężar%|ciężar kg] [RIR n]}; zamiast powtórzeń może być czas,
 * np. {@code 3×30s}; „+” oznacza AMRAP. Grupy oddziela przecinek albo średnik, przecinek między cyframi
 * to część dziesiętna (62,5kg).
 */
public final class SetsNotation {

    private static final Pattern GROUP = Pattern.compile(
            "(?:(\\d+)\\s*[x×*]\\s*)?(\\d+)\\s*(s|sek)?\\s*(\\+)?\\s*"
                    + "(?:@?\\s*(\\d+(?:\\.\\d+)?)\\s*(%|kg))?\\s*(?:rir\\s*(\\d+))?",
            Pattern.CASE_INSENSITIVE);

    private SetsNotation() {
    }

    public static SessionSpec parse(String text) {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Sesja nie może być pusta, np. 3×5 @80%");
        }
        String normalized = text.trim().replaceAll("(\\d),(\\d)", "$1.$2");
        List<SetSpec> sets = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (String raw : normalized.split("[;,]")) {
            String group = raw.trim();
            if (group.isEmpty()) {
                continue;
            }
            Matcher m = GROUP.matcher(group);
            if (!m.matches()) {
                errors.add("Nie rozumiem „" + group + "”. Przykład: 3×5 @80% RIR2 albo 4×10 @60kg");
                continue;
            }
            int count = m.group(1) == null ? 1 : Integer.parseInt(m.group(1));
            int value = Integer.parseInt(m.group(2));
            boolean duration = m.group(3) != null;
            boolean amrap = m.group(4) != null;
            Double load = m.group(5) == null ? null : Double.parseDouble(m.group(5));
            boolean percent = "%".equals(m.group(6));
            Integer rir = m.group(7) == null ? null : Integer.parseInt(m.group(7));
            if (count < 1 || count > 20) errors.add("„" + group + "”: liczba serii musi mieć 1–20");
            if (!duration && (value < 1 || value > 100)) errors.add("„" + group + "”: powtórzenia muszą mieć 1–100");
            if (duration && (value < 1 || value > 3600)) errors.add("„" + group + "”: czas musi mieć 1–3600 s");
            if (percent && (load <= 0 || load > 150)) errors.add("„" + group + "”: procent musi mieć 0–150");
            if (rir != null && rir > 5) errors.add("„" + group + "”: RIR musi mieć 0–5");
            SetSpec set = new SetSpec(duration ? null : value, duration ? value : null,
                    load != null && !percent ? load : null, percent ? load : null, rir, amrap);
            for (int i = 0; i < count; i++) {
                sets.add(set);
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        if (sets.isEmpty()) {
            throw new ValidationException("Sesja nie może być pusta, np. 3×5 @80%");
        }
        return new SessionSpec(sets);
    }

    public static String format(SessionSpec session) {
        StringBuilder out = new StringBuilder();
        List<SetSpec> sets = session.sets();
        int i = 0;
        while (i < sets.size()) {
            SetSpec set = sets.get(i);
            int count = 1;
            while (i + count < sets.size() && sets.get(i + count).equals(set)) {
                count++;
            }
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(count).append('×');
            if (set.durationSec() != null) {
                out.append(set.durationSec()).append('s');
            } else {
                out.append(set.reps() == null ? 1 : set.reps());
            }
            if (set.amrap()) {
                out.append('+');
            }
            if (set.percent() != null) {
                out.append(" @").append(number(set.percent())).append('%');
            } else if (set.weightKg() != null) {
                out.append(" @").append(number(set.weightKg())).append("kg");
            }
            if (set.rir() != null) {
                out.append(" RIR").append(set.rir());
            }
            i += count;
        }
        return out.toString();
    }

    private static String number(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%s", value).replace('.', ',');
    }
}
