package pl.trening.feature.training.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.ActivePlanStatus;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.OnEndAction;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.WorkoutSession;
import pl.trening.domain.training.model.WorkoutSet;
import pl.trening.feature.training.data.plan.ActivePlanEntity;
import pl.trening.feature.training.data.plan.PlanTemplateEntity;
import pl.trening.feature.training.data.schedule.PlannedSetEntity;
import pl.trening.feature.training.data.schedule.ScheduledWorkoutEntity;
import pl.trening.feature.training.data.session.WorkoutSessionEntity;
import pl.trening.feature.training.data.session.WorkoutSetEntity;

/** Zapis do tabel Room i odczyt dają ten sam obiekt domenowy (bez urządzenia, na JVM). */
class EntityMappingTest {

    @Test
    void planTemplateKeepsCycleWithRestDays() {
        PlanTemplate t = new PlanTemplate("p1", "Push Pull", null,
                List.of(CycleSlot.workout("a"), CycleSlot.REST, CycleSlot.workout("b"), CycleSlot.REST, CycleSlot.REST),
                6, OnEndAction.REPEAT_WITH_INCREMENT, 2.5, true, 10L, false);
        assertEquals(t, PlanTemplateEntity.from(t).toDomain());
    }

    @Test
    void datesSurviveAsEpochDays() {
        LocalDate monday = LocalDate.of(2026, 11, 30);
        ActivePlan plan = new ActivePlan("ap", "p1", monday, ActivePlanStatus.ACTIVE, 1L, false);
        ScheduledWorkout s = new ScheduledWorkout("s1", "ap", "a", 3, 1, 2, monday.plusDays(5), 2,
                ScheduledStatus.DONE, "sess", 5L, false);
        assertEquals(plan, ActivePlanEntity.from(plan).toDomain());
        assertEquals(s, ScheduledWorkoutEntity.from(s).toDomain());
    }

    @Test
    void setsKeepNullableFields() {
        PlannedSet planned = new PlannedSet("ps", "s1", "bench", 0, 1, 6, null, 100.0, 2, false, true, 3L, false);
        WorkoutSet done = new WorkoutSet("ws", "sess", "plank", 1, 1, null, null, 60, null, "ok", 7L, null, 7L, false);
        WorkoutSession session = new WorkoutSession("sess", 1L, null, null, null, 1L, false);
        assertEquals(planned, PlannedSetEntity.from(planned).toDomain());
        assertEquals(done, WorkoutSetEntity.from(done).toDomain());
        assertEquals(session, WorkoutSessionEntity.from(session).toDomain());
    }
}
