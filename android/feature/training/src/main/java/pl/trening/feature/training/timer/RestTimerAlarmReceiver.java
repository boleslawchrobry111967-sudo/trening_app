package pl.trening.feature.training.timer;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import pl.trening.feature.training.R;

/** Koniec przerwy: głośne powiadomienie z wibracją w miejsce odliczania. */
public final class RestTimerAlarmReceiver extends BroadcastReceiver {
    @SuppressLint("MissingPermission") // sprawdzane w RestTimer.canNotify
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!RestTimer.canNotify(context)) {
            return;
        }
        NotificationManagerCompat.from(context).notify(RestTimer.NOTIFICATION_ID,
                new NotificationCompat.Builder(context, RestTimer.CHANNEL_END)
                        .setSmallIcon(R.drawable.ic_training)
                        .setContentTitle(context.getString(R.string.rest_finished))
                        .setContentText(context.getString(R.string.rest_finished_sub))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setAutoCancel(true)
                        .setTimeoutAfter(60_000)
                        .setContentIntent(RestTimer.openApp(context))
                        .build());
    }
}
