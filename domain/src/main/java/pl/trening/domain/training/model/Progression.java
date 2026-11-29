package pl.trening.domain.training.model;

import java.util.List;

/** Progresja ćwiczenia na kolejne sesje (contracts/plan-template-format.md, sekcja Progresja). */
public sealed interface Progression {

    ProgressionType type();

    /** Czy ciężary liczone są od maksa treningowego (progresja PERCENT albo serie z {@code percent}). */
    default boolean usesTrainingMax() {
        if (this instanceof Percent) {
            return true;
        }
        java.util.List<SessionSpec> sessions = this instanceof Table t ? t.sessions()
                : this instanceof Linear l ? java.util.List.of(l.start()) : java.util.List.of();
        return sessions.stream().flatMap(s -> s.sets().stream()).anyMatch(set -> set.percent() != null);
    }

    /** Tabela sesja po sesji (A1, A2…); po końcu tabela zaczyna się od początku. */
    record Table(List<SessionSpec> sessions) implements Progression {
        public Table {
            sessions = List.copyOf(sessions);
        }

        @Override public ProgressionType type() { return ProgressionType.TABLE; }
    }

    /** Stały przyrost ciężaru co {@code everySessions} sesji (np. 5x5). */
    record Linear(SessionSpec start, double incrementKg, int everySessions) implements Progression {
        @Override public ProgressionType type() { return ProgressionType.LINEAR; }
    }

    /** Serie w % maksa treningowego (np. 5/3/1), zaokrąglane do {@code roundingKg}. */
    record Percent(List<SessionSpec> sessions, double roundingKg) implements Progression {
        public Percent {
            sessions = List.copyOf(sessions);
        }

        @Override public ProgressionType type() { return ProgressionType.PERCENT; }
    }
}
