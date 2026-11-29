package pl.trening.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.hilt.work.HiltWorkerFactory;
import androidx.work.Configuration;
import dagger.hilt.android.HiltAndroidApp;
import java.util.Set;
import javax.inject.Inject;
import pl.trening.core.common.AppExecutors;
import pl.trening.core.common.feature.FeatureModule;

@HiltAndroidApp
public class TreningApplication extends Application implements Configuration.Provider {

    @Inject HiltWorkerFactory workerFactory;
    @Inject Set<FeatureModule> modules;
    @Inject AppExecutors executors;

    @Override
    public void onCreate() {
        super.onCreate();
        // Domyślnie tryb ciemny (T007); później przełącznik w ustawieniach
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        // Przygotowanie modułów poza wątkiem UI, żeby start trwał < 2 s (SC-002)
        executors.io().execute(() -> modules.forEach(FeatureModule::onAppStart));
    }

    @NonNull
    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder().setWorkerFactory(workerFactory).build();
    }
}
