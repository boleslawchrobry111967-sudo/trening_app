package pl.trening.feature.training;

import javax.inject.Inject;
import javax.inject.Singleton;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.training.builtin.BuiltInCatalog;
import pl.trening.domain.training.port.ExerciseRepository;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.feature.training.data.exercise.ExerciseDao;
import pl.trening.feature.training.data.plan.PlanDao;

/**
 * Start modułu: wbudowane ćwiczenia i szablony planów przy pierwszym uruchomieniu (T017, T044)
 * oraz codzienne przesunięcie kalendarza (T047). Wywoływać poza wątkiem UI.
 */
@Singleton
public final class TrainingSetup {
    private final ExerciseDao exerciseDao;
    private final PlanDao planDao;
    private final ExerciseRepository exercises;
    private final PlanService plans;
    private final TransactionRunner tx;

    @Inject
    TrainingSetup(ExerciseDao exerciseDao, PlanDao planDao, ExerciseRepository exercises, PlanService plans,
                  TransactionRunner tx) {
        this.exerciseDao = exerciseDao;
        this.planDao = planDao;
        this.exercises = exercises;
        this.plans = plans;
        this.tx = tx;
    }

    public synchronized void prepare() {
        tx.run(() -> {
            if (exerciseDao.count() == 0) {
                BuiltInCatalog.exercises().forEach(exercises::save);
            }
            if (planDao.countBuiltIn() == 0) {
                BuiltInCatalog.planTemplatesJson().forEach(json -> plans.importTemplate(json, true));
            }
        });
        tx.run(plans::maintain);
    }
}
