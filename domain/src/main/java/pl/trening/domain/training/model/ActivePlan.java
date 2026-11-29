package pl.trening.domain.training.model;

import java.time.LocalDate;

/** Wybrany plan z datą startu (data-model.md: ActivePlan). */
public record ActivePlan(String id, String planTemplateId, LocalDate startDate, ActivePlanStatus status,
                         long updatedAt, boolean deleted) {

    public ActivePlan withStatus(ActivePlanStatus newStatus, long now) {
        return new ActivePlan(id, planTemplateId, startDate, newStatus, now, deleted);
    }
}
