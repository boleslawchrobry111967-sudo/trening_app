package pl.trening.app;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import pl.trening.core.database.profile.UserProfileDao;
import pl.trening.core.database.profile.UserProfileEntity;
import pl.trening.feature.training.data.exercise.ExerciseDao;
import pl.trening.feature.training.data.exercise.ExerciseEntity;
import pl.trening.feature.training.data.plan.ActivePlanEntity;
import pl.trening.feature.training.data.plan.PlanDao;
import pl.trening.feature.training.data.plan.PlanTemplateEntity;
import pl.trening.feature.training.data.plan.TrainingMaxEntity;
import pl.trening.feature.training.data.schedule.PlannedSetEntity;
import pl.trening.feature.training.data.schedule.ScheduleDao;
import pl.trening.feature.training.data.schedule.ScheduledWorkoutEntity;
import pl.trening.feature.training.data.session.SessionDao;
import pl.trening.feature.training.data.session.WorkoutSessionEntity;
import pl.trening.feature.training.data.session.WorkoutSetEntity;
import pl.trening.feature.training.data.workout.WorkoutDao;
import pl.trening.feature.training.data.workout.WorkoutEntity;
import pl.trening.feature.training.data.workout.WorkoutExerciseEntity;

/**
 * Jedna baza aplikacji. Leży w {@code app}, bo tylko {@code app} zna wszystkie moduły; moduły
 * dostarczają encje i DAO, a rdzeń nie zależy od modułów (contracts/feature-module.md).
 * Przed pierwszym wydaniem APK schemat zostaje w wersji 1; po wydaniu każda zmiana wymaga migracji (T040).
 */
@Database(
        version = 1,
        exportSchema = true,
        entities = {
                UserProfileEntity.class,
                ExerciseEntity.class,
                WorkoutEntity.class,
                WorkoutExerciseEntity.class,
                PlanTemplateEntity.class,
                TrainingMaxEntity.class,
                ActivePlanEntity.class,
                ScheduledWorkoutEntity.class,
                PlannedSetEntity.class,
                WorkoutSessionEntity.class,
                WorkoutSetEntity.class,
        })
public abstract class AppDatabase extends RoomDatabase {
    public abstract UserProfileDao userProfileDao();

    public abstract ExerciseDao exerciseDao();

    public abstract WorkoutDao workoutDao();

    public abstract PlanDao planDao();

    public abstract ScheduleDao scheduleDao();

    public abstract SessionDao sessionDao();
}
