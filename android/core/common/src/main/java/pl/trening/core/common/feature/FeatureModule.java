package pl.trening.core.common.feature;

import androidx.annotation.IdRes;
import androidx.lifecycle.LiveData;
import com.google.gson.JsonObject;
import java.util.List;

/**
 * Moduł funkcjonalny aplikacji (contracts/feature-module.md). Rdzeń zna tylko ten interfejs,
 * nigdy konkretnych klas modułów (constitution.md, zasada II).
 */
public interface FeatureModule {
    /** Stały identyfikator, np. "training". Klucz sekcji w pliku kopii. */
    String id();

    /** Przygotowanie modułu przy starcie aplikacji (dane wbudowane, prace w tle). Wywoływane poza wątkiem UI. */
    default void onAppStart() {}

    /** Kafelek na pulpicie; wartość null, gdy moduł nie ma nic do pokazania. */
    LiveData<DashboardTile> dashboardTile();

    /** Cel nawigacji po dotknięciu kafelka (id grafu nawigacji modułu). */
    @IdRes int navigationGraphId();

    /** Eksport danych modułu do sekcji kopii zapasowej. */
    JsonObject exportBackup();

    /** Walidacja sekcji przed importem; zwraca listę błędów (pusta = poprawna). */
    List<String> validateBackup(JsonObject section, int formatVersion);

    /** Import sekcji w ramach otwartej transakcji (scalanie po id i updatedAt). */
    void importBackup(JsonObject section, int formatVersion);
}
