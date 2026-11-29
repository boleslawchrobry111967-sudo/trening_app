package pl.trening.feature.training.data.plan;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.time.LocalDate;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.ActivePlanStatus;

/** Aktywny plan (data-model.md: ActivePlan). Data jako epoch day. */
@Entity(tableName = "active_plan")
public class ActivePlanEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String planTemplateId = "";
    public long startDate;
    @NonNull public ActivePlanStatus status = ActivePlanStatus.ACTIVE;
    public long updatedAt;
    public boolean deleted;

    public static ActivePlanEntity from(ActivePlan p) {
        ActivePlanEntity e = new ActivePlanEntity();
        e.id = p.id();
        e.planTemplateId = p.planTemplateId();
        e.startDate = p.startDate().toEpochDay();
        e.status = p.status();
        e.updatedAt = p.updatedAt();
        e.deleted = p.deleted();
        return e;
    }

    public ActivePlan toDomain() {
        return new ActivePlan(id, planTemplateId, LocalDate.ofEpochDay(startDate), status, updatedAt, deleted);
    }
}
