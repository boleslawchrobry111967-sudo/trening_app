package pl.trening.domain.training.stats;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.function.Function;
import pl.trening.domain.training.model.WorkoutSet;

/** Objętość, podsumowanie sesji i rekordy osobiste (data-model.md: Wartości wyliczane). */
public final class WorkoutStats {
    private WorkoutStats() {}

    /** Objętość serii = powtórzenia × ciężar; brak ciężaru lub powtórzeń = 0. */
    public static double volume(WorkoutSet set) {
        if (set.reps() == null || set.weightKg() == null) {
            return 0;
        }
        return set.reps() * set.weightKg();
    }

    public static SessionSummary summarize(long startedAt, long endedAt, List<WorkoutSet> sets,
                                           List<PersonalRecord> newRecords) {
        double volume = 0;
        for (WorkoutSet s : sets) {
            volume += volume(s);
        }
        return new SessionSummary(Math.max(0, endedAt - startedAt), volume, sets.size(), newRecords);
    }

    /** Najlepsze wartości w każdej kategorii z podanych serii jednego ćwiczenia. */
    public static Map<PersonalRecord.Kind, PersonalRecord> bests(String exerciseId, List<WorkoutSet> sets) {
        Map<PersonalRecord.Kind, PersonalRecord> best = new EnumMap<>(PersonalRecord.Kind.class);
        for (WorkoutSet s : sets) {
            consider(best, exerciseId, PersonalRecord.Kind.MAX_WEIGHT, s.weightKg(), s);
            consider(best, exerciseId, PersonalRecord.Kind.MAX_ONE_REP_MAX, OneRepMax.epley(s.weightKg(), s.reps()), s);
            double v = volume(s);
            consider(best, exerciseId, PersonalRecord.Kind.MAX_SET_VOLUME, v > 0 ? v : null, s);
            consider(best, exerciseId, PersonalRecord.Kind.MAX_DURATION,
                    s.durationSec() == null ? null : s.durationSec().doubleValue(), s);
        }
        return best;
    }

    /**
     * Nowe rekordy z bieżącej sesji: wartość przekracza maksimum ze wszystkich innych sesji.
     * Pierwsze wykonanie ćwiczenia nie jest liczone jako rekord.
     *
     * @param previousSetsByExercise id ćwiczenia → serie z innych (zakończonych) sesji
     */
    public static List<PersonalRecord> newRecords(List<WorkoutSet> sessionSets,
                                                  Function<String, List<WorkoutSet>> previousSetsByExercise) {
        List<PersonalRecord> out = new ArrayList<>();
        Map<String, List<WorkoutSet>> byExercise = new java.util.LinkedHashMap<>();
        for (WorkoutSet s : sessionSets) {
            byExercise.computeIfAbsent(s.exerciseId(), k -> new ArrayList<>()).add(s);
        }
        byExercise.forEach((exerciseId, sets) -> {
            List<WorkoutSet> previous = previousSetsByExercise.apply(exerciseId).stream()
                    .filter(p -> !p.sessionId().equals(sets.get(0).sessionId())).collect(Collectors.toList());
            if (previous.isEmpty()) {
                return;
            }
            Map<PersonalRecord.Kind, PersonalRecord> before = bests(exerciseId, previous);
            bests(exerciseId, sets).forEach((kind, record) -> {
                PersonalRecord old = before.get(kind);
                if (old == null || record.value() > old.value() + 1e-9) {
                    out.add(record);
                }
            });
        });
        return out;
    }

    private static void consider(Map<PersonalRecord.Kind, PersonalRecord> best, String exerciseId,
                                 PersonalRecord.Kind kind, Double value, WorkoutSet set) {
        if (value == null) {
            return;
        }
        PersonalRecord current = best.get(kind);
        if (current == null || value > current.value()) {
            best.put(kind, new PersonalRecord(exerciseId, kind, value, set.id()));
        }
    }
}
