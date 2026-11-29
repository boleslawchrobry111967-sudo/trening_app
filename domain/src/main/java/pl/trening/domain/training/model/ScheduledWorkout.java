package pl.trening.domain.training.model;

import java.time.LocalDate;

/**
 * Trening w kalendarzu (data-model.md: ScheduledWorkout).
 *
 * @param sequence      pozycja w całym harmonogramie (0, 1, 2…)
 * @param round         numer powtórzenia planu (1 = pierwsze przejście)
 * @param sessionIndex  numer wykonania danego treningu w rundzie (A1, A2…)
 * @param gapBeforeDays dni przerwy przed tym treningiem wynikające z cyklu
 */
public record ScheduledWorkout(
        String id,
        String activePlanId,
        String workoutId,
        int sequence,
        int round,
        int sessionIndex,
        LocalDate date,
        int gapBeforeDays,
        ScheduledStatus status,
        String sessionId,
        long updatedAt,
        boolean deleted) {

    public ScheduledWorkout withDate(LocalDate newDate, long now) {
        return new ScheduledWorkout(id, activePlanId, workoutId, sequence, round, sessionIndex, newDate,
                gapBeforeDays, status, sessionId, now, deleted);
    }

    public ScheduledWorkout done(String doneSessionId, long now) {
        return new ScheduledWorkout(id, activePlanId, workoutId, sequence, round, sessionIndex, date,
                gapBeforeDays, ScheduledStatus.DONE, doneSessionId, now, deleted);
    }

    public boolean isPlanned() {
        return status == ScheduledStatus.PLANNED && !deleted;
    }
}
