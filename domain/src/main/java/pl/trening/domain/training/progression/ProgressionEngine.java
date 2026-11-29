package pl.trening.domain.training.progression;

import java.util.ArrayList;
import java.util.List;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.Progression;
import pl.trening.domain.training.model.SessionSpec;
import pl.trening.domain.training.model.SetSpec;

/**
 * Wylicza serie konkretnej sesji z opisu progresji (research.md, punkt 13).
 * Wynik zawsze zawiera ciężar w kg (albo null dla ćwiczeń bez obciążenia) i może być potem ręcznie poprawiony.
 */
public final class ProgressionEngine {

    /**
     * @param progression  opis progresji ćwiczenia
     * @param sessionIndex numer sesji w rundzie, od 1 (A1 = 1)
     * @param roundOffsetKg dodatkowy ciężar za kolejną rundę planu ({@code REPEAT_WITH_INCREMENT}); 0 w pierwszej
     * @param trainingMaxKg maks treningowy (wymagany dla {@link Progression.Percent})
     */
    public List<SetSpec> resolve(Progression progression, int sessionIndex, double roundOffsetKg, Double trainingMaxKg) {
        if (sessionIndex < 1) {
            throw new IllegalArgumentException("sessionIndex musi być >= 1");
        }
        if (progression instanceof Progression.Table table) {
            SessionSpec session = cyclic(table.sessions(), sessionIndex);
            return offset(session.sets(), roundOffsetKg);
        }
        if (progression instanceof Progression.Linear linear) {
            int every = Math.max(1, linear.everySessions());
            double add = linear.incrementKg() * ((sessionIndex - 1) / every) + roundOffsetKg;
            return offset(linear.start().sets(), add);
        }
        if (progression instanceof Progression.Percent percent) {
            if (trainingMaxKg == null || trainingMaxKg <= 0) {
                throw new ValidationException("Brak maksa treningowego dla progresji procentowej");
            }
            double max = trainingMaxKg + roundOffsetKg;
            SessionSpec session = cyclic(percent.sessions(), sessionIndex);
            List<SetSpec> out = new ArrayList<>();
            for (SetSpec set : session.sets()) {
                if (set.percent() == null) {
                    out.add(set);
                } else {
                    out.add(set.withWeightKg(round(set.percent() / 100.0 * max, percent.roundingKg())));
                }
            }
            return out;
        }
        throw new IllegalArgumentException("Nieznany typ progresji: " + progression);
    }

    static double round(double value, double step) {
        if (step <= 0) {
            return value;
        }
        return Math.round(value / step) * step;
    }

    private static SessionSpec cyclic(List<SessionSpec> sessions, int sessionIndex) {
        if (sessions.isEmpty()) {
            throw new ValidationException("Progresja nie ma żadnej sesji");
        }
        return sessions.get((sessionIndex - 1) % sessions.size());
    }

    private static List<SetSpec> offset(List<SetSpec> sets, double addKg) {
        List<SetSpec> out = new ArrayList<>(sets.size());
        for (SetSpec set : sets) {
            out.add(set.weightKg() == null || addKg == 0 ? set : set.withWeightKg(set.weightKg() + addKg));
        }
        return out;
    }
}
