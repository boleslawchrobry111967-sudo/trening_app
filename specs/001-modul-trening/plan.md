# Implementation Plan: Moduł Trening (MVP)

**Branch**: `001-modul-trening` | **Date**: 2026-11-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/001-modul-trening/spec.md`

## Summary

Natywna aplikacja na Androida w **Javie**, działająca w pełni offline. Dane w lokalnej bazie
Room (SQLite), interfejs na widokach XML z Material Components, architektura MVVM.
Kod podzielony na moduły Gradle: rdzeń (`core:*`) i moduł funkcjonalny `feature:training`,
tak aby kolejne moduły (np. dieta) dało się dodać bez zmian w module Trening.
Sercem modułu są plany treningowe: biblioteka treningów, szablony planów w JSON (cykl treningów
i przerw, progresja tabelaryczna, liniowa lub procentowa) i kalendarz, który przesuwa się po
opuszczonym treningu. Brak serwera w v1; kopia zapasowa to plik JSON zapisywany przez systemowy
wybór pliku.
Szczegóły decyzji: [research.md](./research.md).

## Technical Context

**Language/Version**: Java 17 (kompilacja z Android Gradle Plugin 8.x, desugaring bibliotek Java 8+ dla `java.time` na API 26)

**Primary Dependencies**: AndroidX (AppCompat, Fragment, Navigation, Lifecycle ViewModel + LiveData, WorkManager), Material Components (w tym widok kalendarza), Room, Hilt, MPAndroidChart, Gson

**Storage**: Room (SQLite) na urządzeniu; eksport/import kopii jako plik JSON (Storage Access Framework)

**Testing**: JUnit 5 (testy jednostkowe logiki: 1RM, objętość, rekordy, import/eksport), testy instrumentalne Room (AndroidX Test + JUnit 4, wymagane przez runner Androida), Espresso dla kluczowych ścieżek UI

**Target Platform**: Android 8.0+ (minSdk 26), targetSdk aktualny wymagany przez Google Play

**Project Type**: mobile-app (Android, wielomodułowy Gradle); backend Spring Boot dopiero w etapie 2

**Performance Goals**: zimny start < 2 s; zapis serii bez odczuwalnego opóźnienia (zapis do bazy poza wątkiem UI, < 100 ms)

**Constraints**: 100% funkcji offline; brak uprawnienia INTERNET w v1; minutnik przerwy działa przy zgaszonym ekranie z dokładnością do 2 s

**Scale/Scope**: jeden użytkownik na telefon, kilkanaście osób łącznie; ok. 15 ekranów; rzędu tysięcy sesji i dziesiątek tysięcy serii na użytkownika w ciągu kilku lat

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Zasada | Jak plan ją spełnia | Status |
|---|---|---|
| I. Offline-first | Room jako jedyne źródło danych, brak sieci w v1 | ✅ |
| II. Platforma modułowa | `feature:training` zależy tylko od `core:*`; kafelki modułów przez interfejs `FeatureModule` w `core:common` ([kontrakt](./contracts/feature-module.md)) | ✅ |
| III. Szybkość podczas treningu | Podpowiedź z poprzedniej serii, przycisk „Zapisz serię” jako główna akcja, zapis asynchroniczny | ✅ |
| IV. Prywatność i własność danych | Dane tylko lokalnie, pełny eksport/import ([format kopii](./contracts/backup-format.md)) | ✅ |
| V. Gotowość na synchronizację | Każda encja: `id` UUID, `updatedAt`, `deleted` ([model danych](./data-model.md)) | ✅ |
| VI. Prostota i etapowanie | Bez serwera, bez kont, bez Kotlina i Compose; jedna biblioteka na potrzebę | ✅ |

Po fazie 1 (projekt): wynik bez zmian, brak naruszeń do uzasadnienia.

## Project Structure

### Documentation (this feature)

```text
specs/001-modul-trening/
├── spec.md
├── plan.md              # ten plik
├── research.md          # decyzje techniczne (faza 0)
├── data-model.md        # model danych (faza 1)
├── quickstart.md        # scenariusze weryfikacji (faza 1)
├── contracts/
│   ├── backup-format.md # format pliku kopii zapasowej
│   ├── feature-module.md# kontrakt modułu funkcjonalnego
│   └── plan-template-format.md # format szablonu planu (JSON)
└── tasks.md             # powstaje w /speckit-tasks
```

### Source Code (repository root)

```text
android/
├── settings.gradle
├── build.gradle
├── gradle/libs.versions.toml          # wersje bibliotek w jednym miejscu
├── app/                               # Application, Hilt, nawigacja, pulpit z kafelkami
│   └── src/main/java/pl/trening/app/
├── core/
│   ├── common/                        # FeatureModule, jednostki, czas, UUID
│   ├── database/                      # AppDatabase (Room), migracje
│   ├── backup/                        # eksport/import JSON
│   └── ui/                            # motyw (ciemny), wspólne komponenty
└── feature/
    └── training/
        ├── src/main/java/pl/trening/feature/training/
        │   ├── data/                  # encje, DAO, repozytoria
        │   ├── domain/                # obliczenia: 1RM, objętość, rekordy, ProgressionEngine, ScheduleEngine
        │   ├── ui/                    # fragmenty, ViewModele, adaptery
        │   └── timer/                 # minutnik przerwy (foreground service)
        ├── src/test/                  # JUnit 5
        └── src/androidTest/           # Room + Espresso
```

Backend (etap 2) powstanie później w katalogu `backend/` (Java 21 + Spring Boot 3) i nie
jest częścią tego planu.

**Structure Decision**: aplikacja w katalogu `android/` jako projekt Gradle z modułami
`app`, `core:common`, `core:database`, `core:backup`, `core:ui`, `feature:training`.
Katalog główny repozytorium zostaje na dokumentację, specyfikacje i przyszły `backend/`.

## Complexity Tracking

Brak naruszeń konstytucji.
