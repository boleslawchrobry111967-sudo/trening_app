package pl.trening.app.di;

import android.content.Context;
import androidx.room.Room;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;
import pl.trening.app.AppDatabase;
import pl.trening.core.database.TransactionRunner;
import pl.trening.core.database.profile.RoomProfileRepository;
import pl.trening.domain.common.Clock;
import pl.trening.domain.common.ProfileRepository;
import pl.trening.feature.training.data.exercise.ExerciseDao;
import pl.trening.feature.training.data.plan.PlanDao;
import pl.trening.feature.training.data.schedule.ScheduleDao;
import pl.trening.feature.training.data.session.SessionDao;
import pl.trening.feature.training.data.workout.WorkoutDao;

/** Baza Room, DAO modułów, transakcje i czas systemowy (T015). */
@Module
@InstallIn(SingletonComponent.class)
public final class DatabaseModule {
    private DatabaseModule() {}

    @Provides @Singleton
    static AppDatabase database(@ApplicationContext Context context) {
        return Room.databaseBuilder(context, AppDatabase.class, "trening.db").build();
    }

    @Provides @Singleton
    static TransactionRunner transactionRunner(AppDatabase db) {
        return new TransactionRunner() {
            @Override
            public <T> T inTransaction(java.util.concurrent.Callable<T> work) {
                return db.runInTransaction(work);
            }
        };
    }

    @Provides @Singleton
    static Clock clock() {
        return Clock.system();
    }

    @Provides
    static ProfileRepository profileRepository(AppDatabase db) {
        return new RoomProfileRepository(db.userProfileDao());
    }

    @Provides static ExerciseDao exerciseDao(AppDatabase db) { return db.exerciseDao(); }

    @Provides static WorkoutDao workoutDao(AppDatabase db) { return db.workoutDao(); }

    @Provides static PlanDao planDao(AppDatabase db) { return db.planDao(); }

    @Provides static ScheduleDao scheduleDao(AppDatabase db) { return db.scheduleDao(); }

    @Provides static SessionDao sessionDao(AppDatabase db) { return db.sessionDao(); }
}
