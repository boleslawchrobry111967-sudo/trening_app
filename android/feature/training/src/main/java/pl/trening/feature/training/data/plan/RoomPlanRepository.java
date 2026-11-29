package pl.trening.feature.training.data.plan;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.inject.Inject;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.TrainingMax;
import pl.trening.domain.training.port.PlanRepository;

/** Adapter Room portu {@link PlanRepository}. */
public final class RoomPlanRepository implements PlanRepository {
    private final PlanDao dao;

    @Inject
    public RoomPlanRepository(PlanDao dao) {
        this.dao = dao;
    }

    @Override public Optional<PlanTemplate> findTemplate(String id) {
        return Optional.ofNullable(dao.findTemplate(id)).map(PlanTemplateEntity::toDomain);
    }

    @Override public List<PlanTemplate> findAllTemplates() {
        return dao.findAllTemplates().stream().map(PlanTemplateEntity::toDomain).collect(Collectors.toList());
    }

    @Override public void saveTemplate(PlanTemplate template) {
        dao.upsertTemplate(PlanTemplateEntity.from(template));
    }

    @Override public Optional<TrainingMax> findTrainingMax(String exerciseId) {
        return Optional.ofNullable(dao.findTrainingMax(exerciseId)).map(TrainingMaxEntity::toDomain);
    }

    @Override public void saveTrainingMax(TrainingMax trainingMax) {
        dao.upsertTrainingMax(TrainingMaxEntity.from(trainingMax));
    }

    @Override public Optional<ActivePlan> findActivePlan() {
        return Optional.ofNullable(dao.findActivePlan()).map(ActivePlanEntity::toDomain);
    }

    @Override public void saveActivePlan(ActivePlan plan) {
        dao.upsertActivePlan(ActivePlanEntity.from(plan));
    }
}
