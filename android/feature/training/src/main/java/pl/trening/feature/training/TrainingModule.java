package pl.trening.feature.training;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.JsonObject;
import dagger.hilt.android.qualifiers.ApplicationContext;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.inject.Inject;
import javax.inject.Singleton;
import pl.trening.core.common.AppExecutors;
import pl.trening.core.common.feature.DashboardTile;
import pl.trening.core.common.feature.FeatureModule;
import pl.trening.domain.common.Clock;
import pl.trening.domain.training.model.ScheduledWorkout;
import pl.trening.domain.training.model.Workout;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.domain.training.usecase.SessionService;
import pl.trening.feature.training.schedule.ScheduleShiftWorker;
import pl.trening.feature.training.timer.RestTimer;

/** Moduł Trening widziany przez rdzeń aplikacji (contracts/feature-module.md). */
@Singleton
public final class TrainingModule implements FeatureModule {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d.MM", new Locale("pl", "PL"));

    private final Context context;
    private final TrainingSetup setup;
    private final PlanService plans;
    private final SessionService sessions;
    private final Clock clock;
    private final AppExecutors executors;
    private final MutableLiveData<DashboardTile> tile = new MutableLiveData<>();

    @Inject
    TrainingModule(@ApplicationContext Context context, TrainingSetup setup, PlanService plans,
                   SessionService sessions, Clock clock, AppExecutors executors) {
        this.context = context;
        this.setup = setup;
        this.plans = plans;
        this.sessions = sessions;
        this.clock = clock;
        this.executors = executors;
    }

    @Override public String id() {
        return "training";
    }

    @Override public void onAppStart() {
        RestTimer.createChannels(context);
        setup.prepare();
        ScheduleShiftWorker.schedule(context);
    }

    @Override public LiveData<DashboardTile> dashboardTile() {
        executors.io().execute(() -> tile.postValue(buildTile()));
        return tile;
    }

    /** Kafelek wg T032 i T052: trwający trening, dzisiejszy trening albo dzień przerwy. */
    DashboardTile buildTile() {
        if (sessions.current().isPresent()) {
            return new DashboardTile(context.getString(R.string.training_tile_continue),
                    context.getString(R.string.training_tile_continue_sub), R.drawable.ic_training);
        }
        Optional<ScheduledWorkout> next = plans.nextWorkout();
        if (next.isEmpty()) {
            return new DashboardTile(context.getString(R.string.training_title),
                    context.getString(R.string.training_tile_no_plan), R.drawable.ic_training);
        }
        ScheduledWorkout s = next.get();
        String name = plans.findWorkout(s.workoutId()).map(Workout::name).orElse("?");
        LocalDate today = clock.today();
        if (!s.date().isAfter(today)) {
            return new DashboardTile(context.getString(R.string.training_tile_today), name, R.drawable.ic_training);
        }
        return new DashboardTile(context.getString(R.string.training_tile_rest),
                context.getString(R.string.training_tile_next, name, DAY.format(s.date())), R.drawable.ic_training);
    }

    @Override public int navigationGraphId() {
        return R.id.nav_training;
    }

    // Kopia zapasowa: US5 (T059–T062)
    @Override public JsonObject exportBackup() {
        return new JsonObject();
    }

    @Override public List<String> validateBackup(JsonObject section, int formatVersion) {
        return List.of("Kopia zapasowa modułu Trening będzie dostępna w kolejnej wersji");
    }

    @Override public void importBackup(JsonObject section, int formatVersion) {
        throw new UnsupportedOperationException("US5");
    }
}
