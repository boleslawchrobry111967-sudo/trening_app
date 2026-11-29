package pl.trening.feature.training.schedule;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.TimeUnit;
import pl.trening.feature.training.TrainingSetup;

/** Codzienne przesunięcie zaległych treningów, ok. północy (FR-006c, T047). */
@HiltWorker
public final class ScheduleShiftWorker extends Worker {
    private static final String NAME = "training-schedule-shift";

    private final TrainingSetup setup;

    @AssistedInject
    public ScheduleShiftWorker(@Assisted @NonNull Context context, @Assisted @NonNull WorkerParameters params,
                               TrainingSetup setup) {
        super(context, params);
        this.setup = setup;
    }

    @NonNull
    @Override
    public Result doWork() {
        setup.prepare();
        return Result.success();
    }

    public static void schedule(Context context) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atTime(LocalTime.of(0, 5));
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(ScheduleShiftWorker.class, 1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, midnight).toMinutes(), TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }
}
