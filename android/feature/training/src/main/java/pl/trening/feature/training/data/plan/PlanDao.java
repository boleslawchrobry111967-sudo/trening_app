package pl.trening.feature.training.data.plan;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

@Dao
public interface PlanDao {
    @Query("SELECT * FROM plan_template WHERE id = :id")
    PlanTemplateEntity findTemplate(String id);

    @Query("SELECT * FROM plan_template WHERE deleted = 0 ORDER BY builtIn DESC, name")
    List<PlanTemplateEntity> findAllTemplates();

    @Query("SELECT COUNT(*) FROM plan_template WHERE builtIn = 1")
    int countBuiltIn();

    @Upsert
    void upsertTemplate(PlanTemplateEntity template);

    @Query("SELECT * FROM training_max WHERE exerciseId = :exerciseId AND deleted = 0 LIMIT 1")
    TrainingMaxEntity findTrainingMax(String exerciseId);

    @Upsert
    void upsertTrainingMax(TrainingMaxEntity trainingMax);

    @Query("SELECT * FROM active_plan WHERE status = 'ACTIVE' AND deleted = 0 ORDER BY updatedAt DESC LIMIT 1")
    ActivePlanEntity findActivePlan();

    @Upsert
    void upsertActivePlan(ActivePlanEntity plan);
}
