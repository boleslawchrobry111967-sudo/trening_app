package pl.trening.feature.training.timer;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import pl.trening.feature.training.R;

/**
 * Minutnik przerwy (FR-009, SC-005): powiadomienie z odliczaniem i alarm na koniec przerwy, który działa
 * przy zgaszonym ekranie i zamkniętej aplikacji. Bez usługi pierwszoplanowej: odliczanie robi system
 * (chronometr w powiadomieniu), a koniec przerwy wyzwala AlarmManager (research.md, punkt 6).
 */
public final class RestTimer {
    static final String CHANNEL_COUNTDOWN = "rest_countdown";
    static final String CHANNEL_END = "rest_end";
    static final int NOTIFICATION_ID = 4101;

    private RestTimer() {}

    public static void createChannels(Context context) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        NotificationChannel countdown = new NotificationChannel(CHANNEL_COUNTDOWN,
                context.getString(R.string.rest_channel_countdown), NotificationManager.IMPORTANCE_LOW);
        countdown.setShowBadge(false);
        NotificationChannel end = new NotificationChannel(CHANNEL_END,
                context.getString(R.string.rest_channel_end), NotificationManager.IMPORTANCE_HIGH);
        end.enableVibration(true);
        end.setVibrationPattern(new long[] {0, 400, 200, 400});
        nm.createNotificationChannel(countdown);
        nm.createNotificationChannel(end);
    }

    /** Startuje (lub restartuje) przerwę; koniec za {@code seconds} sekund. */
    @android.annotation.SuppressLint("MissingPermission") // sprawdzane w canNotify
    public static void start(Context context, int seconds) {
        if (seconds <= 0) {
            cancel(context);
            return;
        }
        long endWall = System.currentTimeMillis() + seconds * 1000L;
        if (canNotify(context)) {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID,
                    new NotificationCompat.Builder(context, CHANNEL_COUNTDOWN)
                            .setSmallIcon(R.drawable.ic_training)
                            .setContentTitle(context.getString(R.string.rest_running))
                            .setWhen(endWall)
                            .setShowWhen(true)
                            .setUsesChronometer(true)
                            .setChronometerCountDown(true)
                            .setOngoing(true)
                            .setOnlyAlertOnce(true)
                            .setContentIntent(openApp(context))
                            .build());
        }
        AlarmManager am = context.getSystemService(AlarmManager.class);
        long trigger = SystemClock.elapsedRealtime() + seconds * 1000L;
        PendingIntent alarm = alarmIntent(context);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, alarm);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, alarm);
        }
    }

    public static void cancel(Context context) {
        context.getSystemService(AlarmManager.class).cancel(alarmIntent(context));
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID);
    }

    static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    static PendingIntent openApp(Context context) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent alarmIntent(Context context) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, RestTimerAlarmReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
