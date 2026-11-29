package pl.trening.feature.training.di;

import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import dagger.multibindings.IntoSet;
import javax.inject.Singleton;
import pl.trening.core.common.feature.FeatureModule;
import pl.trening.domain.common.Clock;
import pl.trening.domain.training.port.ExerciseRepository;
import pl.trening.domain.training.port.PlanRepository;
import pl.trening.domain.training.port.ScheduleRepository;
import pl.trening.domain.training.port.SessionRepository;
import pl.trening.domain.training.port.WorkoutRepository;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.domain.training.usecase.SessionService;
import pl.trening.feature.training.TrainingModule;
import pl.trening.feature.training.data.exercise.RoomExerciseRepository;
import pl.trening.feature.training.data.plan.RoomPlanRepository;
import pl.trening.feature.training.data.schedule.RoomScheduleRepository;
import pl.trening.feature.training.data.session.RoomSessionRepository;
import pl.trening.feature.training.data.workout.RoomWorkoutRepository;

/** Podłączenie adapterów Room do portów domain i rejestracja modułu na pulpicie (T020). */
@Module
@InstallIn(SingletonComponent.class)
public abstract class TrainingHiltModule {

    @Binds abstract ExerciseRepository exercises(RoomExerciseRepository impl);

    @Binds abstract WorkoutRepository workouts(RoomWorkoutRepository impl);

    @Binds abstract PlanRepository plans(RoomPlanRepository impl);

    @Binds abstract ScheduleRepository schedule(RoomScheduleRepository impl);

    @Binds abstract SessionRepository sessions(RoomSessionRepository impl);

    @Binds @IntoSet abstract FeatureModule trainingModule(TrainingModule module);

    @Provides @Singleton
    static PlanService planService(ExerciseRepository exercises, WorkoutRepository workouts, PlanRepository plans,
                                   ScheduleRepository schedule, Clock clock) {
        return new PlanService(exercises, workouts, plans, schedule, clock);
    }

    @Provides @Singleton
    static SessionService sessionService(SessionRepository sessions, ScheduleRepository schedule,
                                         ExerciseRepository exercises, WorkoutRepository workouts, Clock clock) {
        return new SessionService(sessions, schedule, exercises, workouts, clock);
    }
}
