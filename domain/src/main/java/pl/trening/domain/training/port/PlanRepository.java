package pl.trening.domain.training.port;

import java.util.List;
import java.util.Optional;
import pl.trening.domain.training.model.ActivePlan;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.model.TrainingMax;

/** Port: szablony planów, maksy treningowe i aktywny plan. */
public interface PlanRepository {
    Optional<PlanTemplate> findTemplate(String id);

    List<PlanTemplate> findAllTemplates();

    void saveTemplate(PlanTemplate template);

    Optional<TrainingMax> findTrainingMax(String exerciseId);

    void saveTrainingMax(TrainingMax trainingMax);

    Optional<ActivePlan> findActivePlan();

    void saveActivePlan(ActivePlan plan);
}
