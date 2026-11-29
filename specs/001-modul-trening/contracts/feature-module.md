# Kontrakt: moduł funkcjonalny

Interfejs w `core:common`, który implementuje każdy moduł (`feature:training`, w przyszłości
`feature:diet`). Rdzeń zna tylko ten interfejs, nigdy konkretnych klas modułów (zasada II).

```java
public interface FeatureModule {
    /** Stały identyfikator, np. "training". Klucz sekcji w pliku kopii. */
    String id();

    /** Przygotowanie przy starcie aplikacji (dane wbudowane, prace w tle); poza wątkiem UI. */
    default void onAppStart() {}

    /** Kafelek na pulpicie; null, gdy moduł nie ma nic do pokazania. */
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
```

`DashboardTile`: `title` (np. „Dzisiejszy trening”), `subtitle` (np. „Trening A — klatka i plecy”),
`iconRes`.

## Rejestracja

Moduły rejestrują się przez Hilt multibinding (`@IntoSet`). `app` pobiera `Set<FeatureModule>`
i buduje pulpit oraz kopię zapasową bez znajomości konkretnych modułów. Dodanie modułu =
nowy moduł Gradle + jedna linia zależności w `app/build.gradle`.

## Zależności

- `feature:*` → `core:*` (dozwolone)
- `feature:*` → `feature:*` (zabronione; wymiana danych przez interfejsy w `core:common`)
- `app` → wszystkie moduły

## Baza danych

Jedna baza Room (`AppDatabase`) leży w `app`, bo tylko `app` zna wszystkie moduły. Moduł dostarcza
encje i DAO, a `app` rejestruje je w `@Database` i udostępnia DAO przez Hilt. Rdzeń (`core:database`)
daje `TransactionRunner` (jedna transakcja na import) i profil użytkownika.
