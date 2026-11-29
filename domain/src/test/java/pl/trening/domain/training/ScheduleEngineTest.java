package pl.trening.domain.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.OnEndAction;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.schedule.ScheduleEngine;

class ScheduleEngineTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    private static PlanTemplate pushPull(Integer durationCycles, OnEndAction onEnd) {
        return new PlanTemplate("p", "Push Pull", null,
                List.of(CycleSlot.workout("A"), CycleSlot.REST, CycleSlot.workout("B"), CycleSlot.REST, CycleSlot.REST),
                durationCycles, onEnd, onEnd == OnEndAction.REPEAT_WITH_INCREMENT ? 2.5 : null, false, 0, false);
    }

    private static List<ScheduledWorkout> generate(PlanTemplate plan, LocalDate start, int days) {
        return new ScheduleEngine(plan).extend("ap", start, List.of(), start.plusDays(days), 0);
    }

    /** Zastosuj zmiany do listy (jak zapis w repozytorium). */
    private static List<ScheduledWorkout> apply(List<ScheduledWorkout> list, List<ScheduledWorkout> changes) {
        Map<String, ScheduledWorkout> byId = new HashMap<>();
        changes.forEach(c -> byId.put(c.id(), c));
        List<ScheduledWorkout> out = new ArrayList<>();
        list.forEach(s -> out.add(byId.getOrDefault(s.id(), s)));
        return out;
    }

    @Test
    void pushPullFromMondayGivesMonWedSat() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        assertEquals(MONDAY, s.get(0).date());
        assertEquals("A", s.get(0).workoutId());
        assertEquals(MONDAY.plusDays(2), s.get(1).date(), "B w środę");
        assertEquals("B", s.get(1).workoutId());
        assertEquals(MONDAY.plusDays(5), s.get(2).date(), "A w sobotę");
        assertEquals(MONDAY.plusDays(7), s.get(3).date(), "B w poniedziałek");
    }

    @Test
    void sessionIndexCountsEachWorkoutSeparately() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 30);
        assertEquals(List.of(1, 1, 2, 2, 3, 3), s.subList(0, 6).stream().map(ScheduledWorkout::sessionIndex).toList());
    }

    @Test
    void durationAndRoundsWithIncrement() {
        PlanTemplate plan = pushPull(2, OnEndAction.REPEAT_WITH_INCREMENT);
        List<ScheduledWorkout> s = generate(plan, MONDAY, 30);
        assertEquals(1, s.get(3).round());
        assertEquals(2, s.get(4).round(), "po 2 cyklach (4 treningach) zaczyna się runda 2");
        assertEquals(1, s.get(4).sessionIndex(), "w nowej rundzie znów A1");
        assertEquals(s.get(3).date().plusDays(3), s.get(4).date(), "przerwa między rundami jak w cyklu");
    }

    @Test
    void stopEndsPlan() {
        List<ScheduledWorkout> s = generate(pushPull(2, OnEndAction.STOP), MONDAY, 60);
        assertEquals(4, s.size());
    }

    @Test
    void leadingRestShiftsFirstWorkout() {
        PlanTemplate plan = new PlanTemplate("p", "x", null, List.of(CycleSlot.REST, CycleSlot.workout("A")),
                null, OnEndAction.REPEAT, null, false, 0, false);
        List<ScheduledWorkout> s = generate(plan, MONDAY, 6);
        assertEquals(MONDAY.plusDays(1), s.get(0).date());
        assertEquals(MONDAY.plusDays(3), s.get(1).date());
    }

    @Test
    void missedWorkoutShiftsWholeScheduleKeepingGaps() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        // A w poniedziałek nie zrobione, jest wtorek
        List<ScheduledWorkout> changes = ScheduleEngine.shiftOverdue(s, MONDAY.plusDays(1), 1);
        List<ScheduledWorkout> after = apply(s, changes);
        assertEquals(MONDAY.plusDays(1), after.get(0).date(), "A przesunięte na wtorek");
        assertEquals(MONDAY.plusDays(3), after.get(1).date(), "B na czwartek, przerwa 1 dzień zachowana");
        assertEquals(MONDAY.plusDays(6), after.get(2).date(), "A na niedzielę, przerwa 2 dni zachowana");
        assertEquals("A", after.get(0).workoutId());
        assertEquals(1, after.get(0).sessionIndex(), "progresja się nie przesuwa: nadal A1");
    }

    @Test
    void severalDaysAwayPutsNextWorkoutToday() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        LocalDate friday = MONDAY.plusDays(4);
        List<ScheduledWorkout> after = apply(s, ScheduleEngine.shiftOverdue(s, friday, 1));
        assertEquals(friday, after.get(0).date());
        assertEquals(friday.plusDays(2), after.get(1).date());
    }

    @Test
    void nothingToShiftWhenUpToDate() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        assertTrue(ScheduleEngine.shiftOverdue(s, MONDAY, 1).isEmpty());
    }

    @Test
    void doneWorkoutsNeverShift() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        List<ScheduledWorkout> withDone = apply(s, List.of(s.get(0).done("sess", 1)));
        // B w środę opuszczone, jest czwartek
        List<ScheduledWorkout> after = apply(withDone, ScheduleEngine.shiftOverdue(withDone, MONDAY.plusDays(3), 1));
        assertEquals(MONDAY, after.get(0).date(), "wykonane A zostaje w poniedziałek");
        assertEquals(MONDAY.plusDays(3), after.get(1).date());
        assertEquals(MONDAY.plusDays(6), after.get(2).date());
    }

    @Test
    void manualMoveKeepsGapsOfFollowingWorkouts() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        List<ScheduledWorkout> after = apply(s, ScheduleEngine.move(s, s.get(1).id(), MONDAY.plusDays(4), 1));
        assertEquals(MONDAY, after.get(0).date(), "wcześniejsze bez zmian");
        assertEquals(MONDAY.plusDays(4), after.get(1).date());
        assertEquals(MONDAY.plusDays(7), after.get(2).date(), "kolejne A 3 dni po B, jak w cyklu");
    }

    @Test
    void trainingOnRestDayPullsScheduleForward() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        List<ScheduledWorkout> withDone = apply(s, List.of(s.get(0).done("sess", 1)));
        // wtorek (dzień przerwy): użytkownik robi B dzień wcześniej
        List<ScheduledWorkout> after = apply(withDone, ScheduleEngine.move(withDone, s.get(1).id(), MONDAY.plusDays(1), 1));
        assertEquals(MONDAY.plusDays(1), after.get(1).date());
        assertEquals(MONDAY.plusDays(4), after.get(2).date());
    }

    @Test
    void cannotMoveDoneOrBeforeEarlierDone() {
        List<ScheduledWorkout> s = generate(pushPull(null, OnEndAction.REPEAT), MONDAY, 14);
        List<ScheduledWorkout> withDone = apply(s, List.of(s.get(1).done("sess", 1)));
        assertThrows(ValidationException.class, () -> ScheduleEngine.move(withDone, s.get(1).id(), MONDAY, 1));
        assertThrows(ValidationException.class,
                () -> ScheduleEngine.move(withDone, s.get(2).id(), MONDAY.plusDays(1), 1));
    }

    @Test
    void cycleWithoutWorkoutIsRejected() {
        PlanTemplate onlyRest = new PlanTemplate("p", "x", null, List.of(CycleSlot.REST), null, OnEndAction.REPEAT,
                null, false, 0, false);
        assertThrows(ValidationException.class, () -> new ScheduleEngine(onlyRest));
    }
}
