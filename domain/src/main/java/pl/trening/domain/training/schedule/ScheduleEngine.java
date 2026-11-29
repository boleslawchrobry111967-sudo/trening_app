package pl.trening.domain.training.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import pl.trening.domain.common.Ids;
import pl.trening.domain.common.ValidationException;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.OnEndAction;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;

/**
 * Rozpisuje cykl planu w kalendarzu i przesuwa harmonogram (research.md, punkt 14; data-model.md: ScheduledWorkout).
 *
 * <p>Pozycja w harmonogramie ({@code sequence}) wyznacza jednoznacznie trening, rundę i numer sesji,
 * więc przesuwanie zmienia tylko daty, a progresja (A1, A2…) pozostaje nienaruszona.
 */
public final class ScheduleEngine {

    /** Treningi cyklu z liczbą dni przerwy przed każdym (z zawinięciem cyklu). */
    record Slot(String workoutId, int gapBefore, int occurrenceInCycle) {}

    private final PlanTemplate plan;
    private final List<Slot> slots;
    private final int leadingRests;

    public ScheduleEngine(PlanTemplate plan) {
        this.plan = plan;
        List<CycleSlot> cycle = plan.cycle();
        List<Integer> workoutPositions = new ArrayList<>();
        for (int i = 0; i < cycle.size(); i++) {
            if (!cycle.get(i).isRest()) {
                workoutPositions.add(i);
            }
        }
        if (workoutPositions.isEmpty()) {
            throw new ValidationException("Cykl planu musi zawierać co najmniej jeden trening");
        }
        this.leadingRests = workoutPositions.get(0);
        this.slots = new ArrayList<>();
        for (int k = 0; k < workoutPositions.size(); k++) {
            int pos = workoutPositions.get(k);
            int prev = k == 0 ? workoutPositions.get(workoutPositions.size() - 1) - cycle.size() : workoutPositions.get(k - 1);
            String workoutId = cycle.get(pos).workoutId();
            int occurrence = 0;
            for (int j = 0; j < k; j++) {
                if (cycle.get(workoutPositions.get(j)).workoutId().equals(workoutId)) {
                    occurrence++;
                }
            }
            slots.add(new Slot(workoutId, pos - prev - 1, occurrence));
        }
    }

    /** Liczba treningów w jednej rundzie planu, albo -1 gdy plan nie ma końca. */
    public int workoutsPerRound() {
        return plan.durationCycles() == null ? -1 : plan.durationCycles() * slots.size();
    }

    /** Czy pozycja {@code sequence} istnieje (dla STOP po zakończeniu planu — nie). */
    public boolean exists(int sequence) {
        int perRound = workoutsPerRound();
        return perRound < 0 || plan.onEnd() != OnEndAction.STOP || sequence < perRound;
    }

    /** Generuje pierwszy trening planu startującego w {@code startDate}. */
    public ScheduledWorkout first(String activePlanId, LocalDate startDate, long now) {
        return build(activePlanId, 0, startDate.plusDays(leadingRests), now);
    }

    /** Kolejny trening po {@code previous}, z datą wynikającą z przerwy w cyklu; null, gdy plan się skończył. */
    public ScheduledWorkout next(ScheduledWorkout previous, long now) {
        int sequence = previous.sequence() + 1;
        if (!exists(sequence)) {
            return null;
        }
        Slot slot = slotOf(sequence);
        return build(previous.activePlanId(), sequence, previous.date().plusDays(slot.gapBefore() + 1L), now);
    }

    /**
     * Dogenerowuje harmonogram do daty {@code horizon} włącznie.
     *
     * @param existing istniejące treningi planu posortowane po sequence (może być pusta)
     * @return tylko nowe treningi
     */
    public List<ScheduledWorkout> extend(String activePlanId, LocalDate startDate, List<ScheduledWorkout> existing,
                                         LocalDate horizon, long now) {
        List<ScheduledWorkout> created = new ArrayList<>();
        ScheduledWorkout last = existing.isEmpty() ? null : existing.get(existing.size() - 1);
        if (last == null) {
            last = first(activePlanId, startDate, now);
            if (last.date().isAfter(horizon)) {
                return created;
            }
            created.add(last);
        }
        while (true) {
            ScheduledWorkout next = next(last, now);
            if (next == null || next.date().isAfter(horizon)) {
                return created;
            }
            created.add(next);
            last = next;
        }
    }

    /**
     * Przesuwa zaległe treningi: jeśli najbliższy niewykonany jest przed {@code today}, trafia na dziś,
     * a kolejne zachowują swoje przerwy (decyzja 1a). Wykonane się nie przesuwają.
     *
     * @return zmienione treningi (pusta lista, gdy nic nie było zaległe)
     */
    public static List<ScheduledWorkout> shiftOverdue(List<ScheduledWorkout> schedule, LocalDate today, long now) {
        ScheduledWorkout firstPlanned = firstPlanned(schedule);
        if (firstPlanned == null || !firstPlanned.date().isBefore(today)) {
            return List.of();
        }
        return reflow(schedule, firstPlanned.id(), today, now);
    }

    /**
     * Ręczne przeniesienie treningu na inny dzień; wszystkie kolejne niewykonane zachowują przerwy względem niego.
     * Przeniesienie najbliższego treningu na dziś obsługuje też trening w dzień przerwy.
     */
    public static List<ScheduledWorkout> move(List<ScheduledWorkout> schedule, String scheduledId, LocalDate newDate,
                                              long now) {
        ScheduledWorkout target = schedule.stream().filter(s -> s.id().equals(scheduledId)).findFirst()
                .orElseThrow(() -> new ValidationException("Nie ma takiego treningu w kalendarzu"));
        if (!target.isPlanned()) {
            throw new ValidationException("Wykonanego treningu nie można przenieść");
        }
        for (ScheduledWorkout s : schedule) {
            if (s.status() == ScheduledStatus.DONE && s.sequence() < target.sequence() && newDate.isBefore(s.date())) {
                throw new ValidationException("Trening nie może wypaść przed wcześniejszym wykonanym treningiem");
            }
        }
        return reflow(schedule, scheduledId, newDate, now);
    }

    private static List<ScheduledWorkout> reflow(List<ScheduledWorkout> schedule, String fromId, LocalDate fromDate,
                                                 long now) {
        List<ScheduledWorkout> changed = new ArrayList<>();
        boolean started = false;
        LocalDate previousDate = null;
        for (ScheduledWorkout s : schedule) {
            if (!started) {
                if (!s.id().equals(fromId)) {
                    continue;
                }
                started = true;
                previousDate = fromDate;
                if (!s.date().equals(fromDate)) {
                    changed.add(s.withDate(fromDate, now));
                }
                continue;
            }
            if (!s.isPlanned()) {
                continue;
            }
            LocalDate date = previousDate.plusDays(s.gapBeforeDays() + 1L);
            if (!s.date().equals(date)) {
                changed.add(s.withDate(date, now));
            }
            previousDate = date;
        }
        return changed;
    }

    private static ScheduledWorkout firstPlanned(List<ScheduledWorkout> schedule) {
        for (ScheduledWorkout s : schedule) {
            if (s.isPlanned()) {
                return s;
            }
        }
        return null;
    }

    private Slot slotOf(int sequence) {
        return slots.get(sequenceInRound(sequence) % slots.size());
    }

    private int sequenceInRound(int sequence) {
        int perRound = workoutsPerRound();
        return perRound < 0 ? sequence : sequence % perRound;
    }

    private ScheduledWorkout build(String activePlanId, int sequence, LocalDate date, long now) {
        int perRound = workoutsPerRound();
        int round = perRound < 0 ? 1 : sequence / perRound + 1;
        int inRound = sequenceInRound(sequence);
        int cycleNumber = inRound / slots.size();
        Slot slot = slots.get(inRound % slots.size());
        long perCycle = slots.stream().filter(s -> s.workoutId().equals(slot.workoutId())).count();
        int sessionIndex = (int) (cycleNumber * perCycle) + slot.occurrenceInCycle() + 1;
        int gap = sequence == 0 ? 0 : slot.gapBefore();
        return new ScheduledWorkout(Ids.newId(), activePlanId, slot.workoutId(), sequence, round, sessionIndex, date,
                gap, ScheduledStatus.PLANNED, null, now, false);
    }
}
