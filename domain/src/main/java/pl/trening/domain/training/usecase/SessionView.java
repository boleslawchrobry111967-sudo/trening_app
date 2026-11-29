package pl.trening.domain.training.usecase;

import java.util.List;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;
import pl.trening.domain.training.usecase.SessionService.SetInput;

/**
 * Stan trwającego treningu do pokazania na ekranie (T029): ćwiczenia z seriami zaplanowanymi,
 * wykonanymi i podpowiedziami. Ten sam obiekt zwróci przyszłe GET /sessions/current.
 */
public record SessionView(WorkoutSession session, String title, List<ExerciseBlock> exercises) {

    public SessionView {
        exercises = List.copyOf(exercises);
    }

    /** Ćwiczenie w sesji z przerwą między seriami. */
    public record ExerciseBlock(int exerciseOrder, Exercise exercise, int restSec, boolean planned, List<SetRow> sets) {
        public ExerciseBlock {
            sets = List.copyOf(sets);
        }

        /** Odhaczone = wszystkie zaplanowane serie zapisane (dla treningu od zera: co najmniej jedna seria). */
        public boolean complete() {
            return sets.stream().anyMatch(SetRow::done)
                    && sets.stream().filter(r -> r.planned() != null).allMatch(SetRow::done);
        }
    }

    /**
     * Jedna seria: zaplanowana ({@code planned}), wykonana ({@code logged}) i wartości do wpisania
     * jednym dotknięciem ({@code suggestion}: z planu, z poprzedniego razu albo z poprzedniej serii).
     */
    public record SetRow(int setNumber, PlannedSet planned, WorkoutSet logged, SetInput suggestion) {
        public boolean done() {
            return logged != null;
        }
    }
}
