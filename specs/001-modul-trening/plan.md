# Implementation Plan: Moduł Trening (MVP)

**Branch**: `001-modul-trening` | **Date**: 2026-11-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/001-modul-trening/spec.md`

## Summary

Natywna aplikacja na Androida w **Javie**, działająca w pełni offline. Cała logika leży w module
`domain` w czystej Javie (zasada VII), który działa i jest testowany na PC, a później posłuży
serwerowi Spring Boot z REST API ([contracts/rest-api.md](./contracts/rest-api.md)). Dane w lokalnej bazie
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

**Testing**: JUnit 5 na PC dla całego modułu `domain` (progresja, harmonogram, 1RM, rekordy, szablony, kopia zapasowa; repozytoria w pamięci), testy instrumentalne Room (AndroidX Test + JUnit 4, wymagane przez runner Androida), Espresso dla kluczowych ścieżek UI

**Target Platform**: Android 8.0+ (minSdk 26), targetSdk aktualny wymagany przez Google Play

**Project Type**: mobile-app (Android, wielomodułowy Gradle) + biblioteka `domain` w czystej Javie 17; backend Spring Boot z REST API na tym samym `domain` w etapie 2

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
| VII. Rdzeń niezależny od platformy | Moduł `domain` bez Androida; porty repozytoriów, adaptery Room w `feature:training`; testy `domain` na PC | ✅ |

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
domain/                                # czysta Java 17 (java-library), bez Androida i Springa
├── build.gradle
└── src/
    ├── main/java/pl/trening/domain/
    │   ├── common/                    # SyncEntity, Ids, jednostki, Clock, ProfileRepository
    │   ├── backup/                    # format kopii zapasowej, walidacja, scalanie
    │   └── training/
    │       ├── model/                 # obiekty domenowe (Workout, PlanTemplate, ScheduledWorkout, PlannedSet…)
    │       ├── port/                  # interfejsy repozytoriów (WorkoutRepository, ScheduleRepository…)
    │       ├── progression/           # ProgressionEngine (TABLE / LINEAR / PERCENT)
    │       ├── schedule/              # ScheduleEngine (cykl, przesuwanie)
    │       ├── plan/                  # parser i zapis szablonów JSON
    │       ├── stats/                 # 1RM, objętość, rekordy, podsumowanie sesji
    │       └── usecase/               # przypadki użycia = przyszłe endpointy REST
    └── test/java/pl/trening/domain/   # JUnit 5 na PC, repozytoria w pamięci
android/
├── settings.gradle                    # include ':domain' z katalogu ../domain
├── build.gradle
├── gradle/libs.versions.toml
├── app/                               # Application, Hilt, nawigacja, pulpit z kafelkami
├── core/
│   ├── common/                        # FeatureModule (Android: LiveData, zasoby)
│   ├── database/                      # AppDatabase (Room), migracje
│   ├── backup/                        # Storage Access Framework → domain.backup
│   └── ui/                            # motyw (ciemny), wspólne komponenty
└── feature/
    └── training/
        ├── src/main/java/pl/trening/feature/training/
        │   ├── data/                  # encje Room, DAO, adaptery portów z domain
        │   ├── ui/                    # fragmenty, ViewModele (wołają usecase z domain)
        │   ├── schedule/              # WorkManager: dzienne przesuwanie
        │   └── timer/                 # minutnik przerwy (foreground service)
        └── src/androidTest/           # Room + Espresso
backend/                               # etap 2 (lub wcześniej, wg decyzji): Spring Boot 3 + REST na domain
```

**Structure Decision**: logika w osobnym projekcie Gradle `domain/` (czysta Java), dołączanym
do `android/` i w przyszłości do `backend/` przez `settings.gradle`
(`include ':domain'; project(':domain').projectDir = file('../domain')`). Aplikacja Android
w `android/` z modułami `app`, `core:*`, `feature:training`. Uruchamianie na PC: testy
`domain` przez `./gradlew :domain:test`, aplikacja na emulatorze Androida
([research.md](./research.md), punkt 17).

## Complexity Tracking

Brak naruszeń konstytucji.
