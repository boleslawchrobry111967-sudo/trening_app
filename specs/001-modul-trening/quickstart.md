# Quickstart: weryfikacja modułu Trening

## Wymagania

- JDK 17, Android SDK (API 26+), Android Studio lub sam Gradle
- Telefon z Androidem 8.0+ lub emulator

## Budowanie i testy

```bash
cd android
./gradlew test                 # testy jednostkowe JUnit 5 (domain, backup)
./gradlew connectedCheck       # testy Room i Espresso na podłączonym urządzeniu
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/
```

Oczekiwane: wszystkie testy zielone, APK instaluje się przez `adb install`.

## Scenariusze ręczne (włączony tryb samolotowy)

| # | Scenariusz | Oczekiwany wynik | Spec |
|---|---|---|---|
| 1 | Pierwsze uruchomienie, ustaw imię i kg | Pulpit z kafelkiem modułu Trening; biblioteka ma wbudowane ćwiczenia | FR-002, FR-003, FR-014 |
| 2 | Trening od zera: wyciskanie, 3 serie, zakończ | Podsumowanie: czas, objętość, 3 serie | US1, FR-007, FR-010 |
| 3 | Drugi trening z wyciskaniem | Pola serii wypełnione wartościami z poprzedniego razu; zapis 1 dotknięciem | FR-008, SC-001 |
| 4 | Zapisz serię, zgaś ekran na 90 s | Powiadomienie o końcu przerwy (±2 s) | FR-009, SC-005 |
| 5 | W trakcie treningu wymuś zamknięcie aplikacji, otwórz ponownie | Sesja wznowiona z zapisanymi seriami | Edge case |
| 6 | Szablon „Trening A”, przypisz do dzisiaj | Kafelek „Dzisiejszy trening: Trening A”; start z szablonu ma ćwiczenia w kolejności | US2 |
| 7 | Seria z większym ciężarem niż dotąd | Oznaczony nowy rekord w podsumowaniu i na liście rekordów | US3 |
| 8 | Wykres dla wyciskania po kilku sesjach | Przebieg maks. ciężaru, 1RM i objętości | FR-011 |
| 9 | Zmień jednostki na lb | Historia przeliczona, po powrocie na kg identyczne wartości | Edge case |
| 10 | Eksport kopii, odinstaluj, zainstaluj, import | 100% danych odtworzone; drugi import nie tworzy duplikatów | FR-012, SC-004 |
| 11 | Import uszkodzonego pliku | Komunikat o błędzie, dane bez zmian | [backup-format](./contracts/backup-format.md) |

Pomiar startu (SC-002): `adb shell am start -W pl.trening.app/.MainActivity`, `TotalTime` < 2000 ms.
