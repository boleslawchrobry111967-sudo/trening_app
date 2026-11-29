package pl.trening.feature.training;

import android.content.Context;
import android.content.SharedPreferences;
import dagger.hilt.android.qualifiers.ApplicationContext;
import javax.inject.Inject;
import javax.inject.Singleton;
import pl.trening.core.database.TransactionRunner;
import pl.trening.domain.common.Clock;
import pl.trening.domain.training.builtin.BuiltInCatalog;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.domain.training.port.PlanRepository;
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
    private final PlanRepository planRepository;
    private final Clock clock;
    private final SharedPreferences prefs;
    private static final String KEY_PLAN_VERSION = "builtin_plan_version";

    @Inject
    TrainingSetup(@ApplicationContext Context context, ExerciseDao exerciseDao, PlanDao planDao,
                  ExerciseRepository exercises, PlanService plans, TransactionRunner tx, PlanRepository planRepository,
                  Clock clock) {
        this.prefs = context.getSharedPreferences("training", Context.MODE_PRIVATE);
        this.planRepository = planRepository;
        this.clock = clock;
        this.exerciseDao = exerciseDao;
        this.planDao = planDao;
        this.exercises = exercises;
        this.plans = plans;
        this.tx = tx;
    }

    public synchronized void prepare() {
        int installed = prefs.getInt(KEY_PLAN_VERSION, 1);
        tx.run(() -> {
            if (exerciseDao.count() == 0) {
                BuiltInCatalog.exercises().forEach(exercises::save);
            }
            if (planDao.countBuiltIn() == 0) {
                BuiltInCatalog.planTemplatesJson().forEach(json -> plans.importTemplate(json, true));
            } else if (installed < BuiltInCatalog.PLAN_VERSION) {
                // Nowe ćwiczenia wbudowane (np. do planu 6-4-2-5-3-1) przed wczytaniem szablonów
                BuiltInCatalog.exercises().stream().filter(e -> exercises.findById(e.id()).isEmpty())
                        .forEach(exercises::save);
                // Nowsze wbudowane szablony: stare ukryte (soft delete), trwający plan działa dalej na starym
                long now = clock.nowMillis();
                for (PlanTemplate t : planRepository.findAllTemplates()) {
                    if (t.builtIn() && !t.deleted()) {
                        planRepository.saveTemplate(new PlanTemplate(t.id(), t.name(), t.description(), t.cycle(),
                                t.durationCycles(), t.onEnd(), t.onEndIncrementKg(), true, now, true));
                    }
                }
                BuiltInCatalog.planTemplatesJson().forEach(json -> plans.importTemplate(json, true));
            }
        });
        prefs.edit().putInt(KEY_PLAN_VERSION, BuiltInCatalog.PLAN_VERSION).apply();
        tx.run(plans::maintain);
    }
}
