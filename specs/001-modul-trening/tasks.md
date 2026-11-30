---
description: "Lista zadań modułu Trening (MVP)"
---

# Tasks: Moduł Trening (MVP)

**Input**: Dokumenty projektowe z `specs/001-modul-trening/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Tests**: plan.md i konstytucja wymagają testów w CI, więc zadania obejmują testy JUnit 5 na PC
dla modułu `domain` (cała logika, repozytoria w pamięci) i testy instrumentalne Room dla adapterów. Testy UI (Espresso) tylko dla ścieżki US1.

**Organization**: zadania pogrupowane według scenariuszy użytkownika ze spec.md.

## Format: `[ID] [P?] [Story] Opis`

- **[P]**: można robić równolegle (inne pliki, brak zależności od niedokończonych zadań)
- **[Story]**: scenariusz ze spec.md (US1–US5)

## Konwencje ścieżek

Skróty używane w zadaniach (pełne ścieżki od katalogu głównego repozytorium):

- `DOMAIN` = `domain/src/main/java/pl/trening/domain`
- `DOMAIN_TEST` = `domain/src/test/java/pl/trening/domain`
- `APP` = `android/app/src/main/java/pl/trening/app`
- `COMMON` = `android/core/common/src/main/java/pl/trening/core/common`
- `DB` = `android/core/database/src/main/java/pl/trening/core/database`
- `BACKUP` = `android/core/backup/src/main/java/pl/trening/core/backup`
- `CUI` = `android/core/ui/src/main/java/pl/trening/core/ui`
- `TR` = `android/feature/training/src/main/java/pl/trening/feature/training`
- `TR_RES` = `android/feature/training/src/main/res`
- `TR_ATEST` = `android/feature/training/src/androidTest/java/pl/trening/feature/training`

---

## Phase 1: Setup (wspólna infrastruktura)

**Purpose**: szkielet projektu Gradle zgodny z plan.md

- [x] T001 Utwórz projekt `domain/` jako bibliotekę czystej Javy 17 (`java-library`, Gson, JUnit 5, bez zależności Androida ani Springa; constitution.md zasada VII) w `domain/build.gradle`, `domain/settings.gradle`
- [x] T002 Utwórz projekt Gradle w `android/` dołączający `:domain` z `../domain` (plan.md, Structure Decision) oraz z modułami `app`, `core:common`, `core:database`, `core:backup`, `core:ui`, `feature:training` w `android/settings.gradle` i `android/build.gradle` (Gradle wrapper, Java 17, minSdk 26, aktualny targetSdk)
- [x] T003 Zdefiniuj wersje bibliotek (AndroidX AppCompat, Fragment, Navigation, Lifecycle, Material 3, Room, Hilt, MPAndroidChart, Gson, JUnit 5, AndroidX Test, Espresso, desugaring) w `android/gradle/libs.versions.toml` zgodnie z research.md
- [x] T004 [P] Skonfiguruj `build.gradle` każdego modułu: zależności tylko `feature:*` → `core:*` i `app` → wszystkie (contracts/feature-module.md, sekcja Zależności), ViewBinding, desugaring, JUnit 5 dla testów jednostkowych
- [x] T005 [P] Dodaj workflow CI `.github/workflows/android.yml`: JDK 17, `./gradlew :domain:test test assembleDebug` przy każdym PR i pushu do `main`
- [x] T006 [P] Dodaj `android/.gitignore` (build/, .gradle/, local.properties, *.keystore)
- [x] T007 [P] Ustaw motyw Material 3 z domyślnym trybem ciemnym, duże przyciski i polskie zasoby tekstowe w `android/core/ui/src/main/res/values/themes.xml` i `android/core/ui/src/main/res/values/strings.xml`
- [x] T008 Utwórz `TreningApplication` z `@HiltAndroidApp` i `MainActivity` z `NavHostFragment` w `APP/TreningApplication.java`, `APP/MainActivity.java`, `android/app/src/main/AndroidManifest.xml` (bez uprawnienia INTERNET)

---

## Phase 2: Foundational (wymagane przed scenariuszami)

**Purpose**: rdzeń `domain`, porty, baza, wspólne encje, kontrakt modułu

**⚠️ CRITICAL**: żaden scenariusz nie może się zacząć przed końcem tej fazy

- [ ] T009 [P] Utwórz klasę bazową `SyncEntity` z polami `id`, `updatedAt`, `deleted` (data-model.md: wspólne pola) i generator UUID oraz interfejs `Clock` (testowalny czas) w `DOMAIN/common/SyncEntity.java`, `DOMAIN/common/Ids.java`, `DOMAIN/common/Clock.java`
- [x] T010 [P] Utwórz enum `WeightUnit` i klasę `UnitConverter` (kg ↔ lb, zapis zawsze w kg; research.md punkt 10) w `DOMAIN/common/WeightUnit.java`, `DOMAIN/common/UnitConverter.java`
- [x] T011 [P] Utwórz interfejs `FeatureModule` i klasę `DashboardTile` dokładnie wg contracts/feature-module.md w `COMMON/feature/FeatureModule.java`, `COMMON/feature/DashboardTile.java`
- [x] T012 Utwórz obiekty domenowe modułu Trening (rekordy Javy odpowiadające encjom z data-model.md) i interfejsy portów repozytoriów (`ExerciseRepository`, `WorkoutRepository`, `PlanRepository`, `ScheduleRepository`, `SessionRepository`, `ProfileRepository`) w `DOMAIN/training/model/`, `DOMAIN/training/port/`, `DOMAIN/common/ProfileRepository.java`
- [x] T013 [P] Implementacje portów w pamięci do testów na PC w `DOMAIN_TEST/support/InMemoryRepositories.java`
- [x] T014 Utwórz encję `UserProfile` (data-model.md: UserProfile.name, UserProfile.unit, UserProfile.bodyWeightKg) i `UserProfileDao` w `DB/profile/UserProfile.java`, `DB/profile/UserProfileDao.java`
- [x] T015 Utwórz `AppDatabase` (Room, wersja 1, eksport schematu do `android/core/database/schemas/`) z konwerterami typów enum i modułem Hilt `DatabaseModule` w `DB/AppDatabase.java`, `DB/Converters.java`, `DB/di/DatabaseModule.java`; encje modułu Trening rejestrowane w tej samej bazie — **zmiana 2026-11-29:** `AppDatabase` i `DatabaseModule` leżą w `app` (`APP/AppDatabase.java`, `APP/di/DatabaseModule.java`), bo tylko `app` zna wszystkie moduły; `core:database` daje `TransactionRunner` i profil, moduły dają encje i DAO. Typy enum Room zapisuje bez konwerterów, daty jako epoch day
- [x] T016 Utwórz encję `Exercise` (data-model.md: Exercise.name, Exercise.muscleGroup, Exercise.equipment, Exercise.type, Exercise.custom) z enumami `MuscleGroup`, `Equipment`, `ExerciseType` i `ExerciseDao` (zapytania pomijają `deleted = 1`) oraz adapter `RoomExerciseRepository` implementujący port z `domain` w `TR/data/exercise/`
- [x] T017 Przygotuj plik ok. 60 wbudowanych ćwiczeń z polskimi nazwami i stałymi UUID w `TR_RES/raw/exercises_seed.json` oraz `ExerciseSeeder` wczytujący go w `RoomDatabase.Callback.onCreate` (research.md punkt 12) w `TR/data/exercise/ExerciseSeeder.java` — **zmiana:** ćwiczenia wbudowane pochodzą z zasobów `domain` (`BuiltInCatalog`, na razie 30), wczytuje je `TrainingSetup` przy pierwszym starcie razem z szablonami planów
- [ ] T018 [P] Ekran pierwszego uruchomienia i ustawień profilu (imię, jednostki, opcjonalna masa ciała; walidacja wg data-model.md: UserProfile.name, UserProfile.bodyWeightKg) w `APP/profile/ProfileFragment.java`, `APP/profile/ProfileViewModel.java`, `android/app/src/main/res/layout/fragment_profile.xml`
- [x] T019 Pulpit z kafelkami z `Set<FeatureModule>` (Hilt multibinding) w `APP/dashboard/DashboardFragment.java`, `APP/dashboard/DashboardViewModel.java`, `android/app/src/main/res/layout/fragment_dashboard.xml`
- [x] T020 Rejestracja `TrainingModule implements FeatureModule` przez `@IntoSet` (na razie kafelek „Trening” bez planu, eksport/import jako zaślepki) i graf nawigacji modułu w `TR/TrainingModule.java`, `TR/di/TrainingHiltModule.java`, `TR_RES/navigation/nav_training.xml`

**Checkpoint**: aplikacja startuje offline, pokazuje profil i pulpit z kafelkiem Trening

---

## Phase 3: User Story 1 - Zapis treningu na siłowni (Priority: P1) 🎯 MVP

**Goal**: trening od zera lub z kalendarza: odhaczanie serii i ćwiczeń, wpisywanie faktycznego wykonania, minutnik przerwy, odhaczenie całego treningu, podsumowanie

**Independent Test**: quickstart.md scenariusze 2–5 w trybie samolotowym

### Tests for User Story 1

- [x] T021 [P] [US1] Testy JUnit 5 obliczeń objętości serii i podsumowania sesji (data-model.md: Wartości wyliczane, objętość) w `DOMAIN_TEST/training/SessionSummaryCalculatorTest.java`
- [ ] T022 [P] [US1] Test instrumentalny Room: zapis sesji i serii, jedna sesja IN_PROGRESS naraz, podpowiedź z ostatniej zakończonej sesji w `TR_ATEST/data/SessionDaoTest.java`

### Implementation for User Story 1

- [x] T023 [P] [US1] Encja `WorkoutSession` (data-model.md: WorkoutSession.startedAt, WorkoutSession.endedAt, WorkoutSession.scheduledWorkoutId, WorkoutSession.note; stany IN_PROGRESS/FINISHED/porzucona) i `WorkoutSessionDao` w `TR/data/session/`
- [x] T024 [P] [US1] Encja `WorkoutSet` (data-model.md: WorkoutSet.sessionId, WorkoutSet.exerciseId, WorkoutSet.exerciseOrder, WorkoutSet.setNumber, WorkoutSet.reps, WorkoutSet.weightKg, WorkoutSet.durationSec, WorkoutSet.rir, WorkoutSet.plannedSetId, WorkoutSet.note, WorkoutSet.completedAt; pola wymagane zależnie od Exercise.type) z indeksami (data-model.md: Indeksy) i `WorkoutSetDao` w `TR/data/session/`
- [x] T025 [US1] Zapytanie podpowiedzi serii (data-model.md: Wartości wyliczane, podpowiedź serii) w `TR/data/session/WorkoutSetDao.java`
- [x] T026 [US1] Przypadek użycia `SessionService` (start sesji, dodanie ćwiczenia, zapis/odhaczenie serii, zakończenie, porzucenie jako soft delete, wznowienie sesji IN_PROGRESS) w `DOMAIN/training/usecase/SessionService.java` i adapter Room `RoomSessionRepository` (zapis poza wątkiem UI) w `TR/data/session/RoomSessionRepository.java`
- [x] T027 [P] [US1] Testy JUnit 5 `SessionService` na repozytoriach w pamięci w `DOMAIN_TEST/training/SessionServiceTest.java`
- [x] T028 [P] [US1] `SessionSummaryCalculator` (czas, objętość, liczba serii) w `DOMAIN/training/stats/SessionSummaryCalculator.java`
- [x] T029 [US1] Ekran aktywnego treningu: lista ćwiczeń sesji, wybór ćwiczenia z listy, karta serii z polami wypełnionymi podpowiedzią (z planu albo z poprzedniego razu), odhaczenie serii jednym dotknięciem jako akcja główna (SC-001), edycja faktycznych powtórzeń/ciężaru/RIR, odhaczanie ćwiczenia i całego treningu, pola zależne od typu ćwiczenia w `TR/ui/session/ActiveSessionFragment.java`, `TR/ui/session/ActiveSessionViewModel.java`, `TR_RES/layout/fragment_active_session.xml`, `TR_RES/layout/item_set.xml`
- [x] T030 [US1] Minutnik przerwy: foreground service z odliczaniem w powiadomieniu i `AlarmManager.setExactAndAllowWhileIdle` jako zabezpieczenie końca przerwy, prośba o `POST_NOTIFICATIONS` (research.md punkt 6) w `TR/timer/RestTimerService.java`, `TR/timer/RestTimerAlarmReceiver.java`, `android/feature/training/src/main/AndroidManifest.xml` — **zmiana 2026-11-29:** bez usługi pierwszoplanowej: powiadomienie z odliczaniem robi system (chronometr), koniec przerwy wyzwala `AlarmManager` (`TR/timer/RestTimer.java`), bo to prostsze i nie wymaga typu usługi na Androidzie 14 (zasada VI)
- [x] T031 [US1] Ekran podsumowania po treningu (czas, objętość, liczba serii; miejsce na rekordy z US3) w `TR/ui/session/SessionSummaryFragment.java`, `TR_RES/layout/fragment_session_summary.xml`
- [x] T032 [US1] Kafelek pulpitu: „Rozpocznij trening” lub „Kontynuuj trening”, gdy jest sesja IN_PROGRESS, w `TR/TrainingModule.java`
- [ ] T033 [US1] Test Espresso ścieżki: start od zera → 3 serie → zakończenie → podsumowanie w `TR_ATEST/ui/RecordWorkoutFlowTest.java`

**Checkpoint**: MVP: można przeprowadzić i zapisać trening offline

---

## Phase 4: User Story 2 - Plan treningowy w kalendarzu (Priority: P1) 🎯 MVP

**Goal**: biblioteka treningów, szablony planów (JSON), progresja, kalendarz z przesuwaniem

**Independent Test**: quickstart.md scenariusze 6–6e

### Tests for User Story 2

- [x] T034 [P] [US2] Testy JUnit 5 `ProgressionEngine`: tabela A1 6×100 / A2 4×105 / A3 2×110 i zawijanie tabeli, liniowa +2,5 kg co N sesji, procentowa z zaokrągleniem do 2,5 kg, pomijanie serii `manuallyEdited` (contracts/plan-template-format.md, sekcja Progresja) w `DOMAIN_TEST/training/ProgressionEngineTest.java`
- [x] T035 [P] [US2] Testy JUnit 5 `ScheduleEngine`: cykl A, REST, B, REST, REST od poniedziałku daje pn/śr/sob; zaległy trening przesuwa resztę o dzień z zachowaniem `gapBeforeDays`; kilka dni bez otwierania aplikacji; ręczne przeniesienie; trening w dzień przerwy; `DONE` się nie przesuwa; koniec planu wg `onEnd` (data-model.md: ScheduledWorkout) w `DOMAIN_TEST/training/ScheduleEngineTest.java`
- [x] T036 [P] [US2] Testy JUnit 5 parsera i walidacji szablonów (reguły 1–5 z contracts/plan-template-format.md, sekcja Walidacja) w `DOMAIN_TEST/training/plan/PlanTemplateParserTest.java`

### Implementation for User Story 2

- [x] T037 [P] [US2] Encje `Workout` (data-model.md: Workout.name, Workout.description) i `WorkoutExercise` (data-model.md: WorkoutExercise.workoutId, WorkoutExercise.exerciseId, WorkoutExercise.position, WorkoutExercise.restSec, WorkoutExercise.progressionType, WorkoutExercise.progression) z DAO w `TR/data/workout/`
- [x] T038 [P] [US2] Encje `PlanTemplate` (data-model.md: PlanTemplate.name, PlanTemplate.description, PlanTemplate.cycle, PlanTemplate.durationCycles, PlanTemplate.onEnd, PlanTemplate.onEndIncrementKg, PlanTemplate.builtIn) i `TrainingMax` (data-model.md: TrainingMax.exerciseId, TrainingMax.weightKg) z DAO w `TR/data/plan/`
- [x] T039 [P] [US2] Encje `ActivePlan` (data-model.md: ActivePlan.planTemplateId, ActivePlan.startDate, ActivePlan.status), `ScheduledWorkout` (data-model.md: ScheduledWorkout.activePlanId, ScheduledWorkout.workoutId, ScheduledWorkout.round, ScheduledWorkout.sessionIndex, ScheduledWorkout.sequence, ScheduledWorkout.date, ScheduledWorkout.gapBeforeDays, ScheduledWorkout.status, ScheduledWorkout.sessionId) i `PlannedSet` (data-model.md: PlannedSet.scheduledWorkoutId, PlannedSet.exerciseId, PlannedSet.exerciseOrder, PlannedSet.setNumber, PlannedSet.reps, PlannedSet.durationSec, PlannedSet.weightKg, PlannedSet.rir, PlannedSet.amrap, PlannedSet.manuallyEdited) z DAO i indeksami (data-model.md: Indeksy) w `TR/data/schedule/`
- [x] T040 [US2] Zarejestruj nowe encje w `AppDatabase` (przed pierwszym wydaniem APK schemat zostaje w wersji 1; po wydaniu każda zmiana wymaga migracji) w `DB/AppDatabase.java`
- [x] T041 [P] [US2] Model progresji i `ProgressionEngine` (TABLE / LINEAR / PERCENT, research.md punkt 13) w `DOMAIN/training/progression/`
- [x] T042 [P] [US2] `ScheduleEngine`: generowanie harmonogramu z cyklu z wyprzedzeniem 8 tygodni lub do końca planu, przesuwanie zaległych, ręczne przeniesienie, `onEnd` (research.md punkt 14) w `DOMAIN/training/schedule/ScheduleEngine.java`
- [x] T043 [US2] `PlanTemplateParser` i zapis szablonu do JSON wg contracts/plan-template-format.md (mapowanie `exercise` na bibliotekę, nieznane → ćwiczenie własne) w `DOMAIN/training/plan/PlanTemplateParser.java`, `DOMAIN/training/plan/PlanTemplateWriter.java`
- [x] T044 [P] [US2] Wbudowane szablony Push Pull (przykład Bolesława), 5x5 i 5/3/1 w zasobach `domain` (`domain/src/main/resources/pl/trening/domain/builtin/plan_*.json`, wspólne dla PC, Androida i serwera), wczytywane przy pierwszym uruchomieniu z `builtIn = true`
- [ ] T045 [US2] Przypadki użycia `WorkoutService` (CRUD treningów, kopiowanie z nowymi UUID) i `PlanService` (szablony, maksy, aktywacja planu z datą startu, materializacja `PlannedSet` przez `ProgressionEngine`, ręczna poprawka serii z `manuallyEdited = true`, przeliczenie przyszłych sesji po zmianie maksa) z testami na repozytoriach w pamięci w `DOMAIN/training/usecase/WorkoutService.java`, `DOMAIN/training/usecase/PlanService.java`, `DOMAIN_TEST/training/PlanServiceTest.java`
- [x] T046 [US2] Adaptery Room portów `WorkoutRepository`, `PlanRepository`, `ScheduleRepository` w `TR/data/workout/RoomWorkoutRepository.java`, `TR/data/plan/RoomPlanRepository.java`, `TR/data/schedule/RoomScheduleRepository.java`
- [x] T047 [US2] Dzienne przesuwanie harmonogramu: wywołanie `ScheduleEngine` przy starcie aplikacji i zadanie WorkManager o północy w `TR/schedule/ScheduleShiftWorker.java`, `TR/TrainingModule.java`
- [ ] T048 [US2] Ekrany biblioteki treningów i edycji treningu (ćwiczenia z biblioteki ćwiczeń, osobne serie, przerwa, wybór typu progresji i jej parametrów, podgląd tabeli sesji) w `TR/ui/workout/WorkoutListFragment.java`, `TR/ui/workout/WorkoutEditFragment.java`, `TR/ui/workout/ProgressionEditFragment.java`, `TR_RES/layout/fragment_workout_list.xml`, `TR_RES/layout/fragment_workout_edit.xml`, `TR_RES/layout/fragment_progression_edit.xml`
- [ ] T049 [US2] Ekrany planów: lista szablonów (wbudowane i własne), edytor cyklu (treningi i przerwy, czas trwania, zachowanie po końcu), maksy treningowe, wczytanie/zapis JSON przez Storage Access Framework, aktywacja z datą startu w `TR/ui/plan/PlanListFragment.java`, `TR/ui/plan/PlanEditFragment.java`, `TR/ui/plan/ActivatePlanFragment.java`, `TR/ui/plan/ActivatePlanViewModel.java`, `TR_RES/layout/fragment_plan_list.xml`, `TR_RES/layout/fragment_plan_edit.xml` — **częściowo 2026-11-29:** wczytanie i zapis JSON przez SAF oraz aktywacja od dziś są na ekranie modułu (`TR/ui/TrainingHomeFragment.java`); brakuje edytora cyklu i maksów
- [x] T050 [US2] Kalendarz: widok miesiąca z treningami (zaplanowany / wykonany), szczegóły dnia z zaplanowanymi seriami i ręczną poprawką, przeniesienie treningu na inny dzień w `TR/ui/calendar/CalendarFragment.java`, `TR/ui/calendar/ScheduledWorkoutFragment.java`, `TR_RES/layout/fragment_calendar.xml`, `TR_RES/layout/fragment_scheduled_workout.xml`
- [x] T051 [US2] Start treningu z kalendarza: sesja z `scheduledWorkoutId`, serie z `PlannedSet`, przerwa z `WorkoutExercise.restSec`; odhaczenie całego treningu ustawia `ScheduledWorkout.status = DONE` w `DOMAIN/training/usecase/SessionService.java`, `TR/ui/session/ActiveSessionViewModel.java`
- [ ] T052 [US2] Kafelek „Dzisiejszy trening: <nazwa>” lub „Dziś przerwa, następny: <nazwa> <data>” w `TR/TrainingModule.java`
- [x] T074 [US2] Wprowadzenie po wyborze planu (FR-006e): ekran maksów głównych bojów z podpowiedzią i datą startu, potem aktywacja; `PlanService.mainLifts(templateId)` z testem w `DOMAIN/training/usecase/PlanService.java`, `TR/ui/plan/ActivatePlanFragment.java`, `TR/ui/plan/ActivatePlanViewModel.java`, `TR_RES/layout/fragment_activate_plan.xml`
- [x] T075 [US2] Zwijana lista najbliższych treningów (FR-006f) w `TR/ui/TrainingHomeFragment.java`
- [x] T076 [US2] Przegląd ćwiczeń planu przed startem (FR-006g): `PlanDraft`, zapis serii `SetsNotation`, `PlanService.draft/activate(draft…)` z kopią planu, testy w `DOMAIN/training/plan/SetsNotationTest.java` i `PlanServiceTest`; krok „Ćwiczenia” w `TR/ui/plan/ActivatePlanFragment.java`
- [x] T077 [US2] 6-4-2-5-3-1: RM o 5 pkt proc. niżej (6RM 80%, 4RM 85%, 2RM 90%), `PLAN_VERSION` 4

**Checkpoint**: MVP: plan w kalendarzu, trening z planu odhaczony na siłowni, przesuwanie działa

---

## Phase 5: User Story 4 - Biblioteka ćwiczeń (Priority: P2)

**Goal**: przeglądanie, wyszukiwanie, filtrowanie i dodawanie własnych ćwiczeń

**Independent Test**: wyszukać „przysiad”, filtr „nogi”, dodać własne ćwiczenie i użyć go w treningu (spec.md, US4)

- [ ] T053 [P] [US4] Zapytania wyszukiwania po fragmencie nazwy (bez wielkości liter) i filtrowania po `muscleGroup`/`equipment` w `TR/data/exercise/ExerciseDao.java`
- [ ] T054 [US4] Przypadek użycia `ExerciseService`: dodanie własnego ćwiczenia z walidacją unikalności nazwy (data-model.md: Exercise.name), blokada edycji wbudowanych (Exercise.custom = false), usunięcie jako soft delete, z testem na repozytoriach w pamięci, w `DOMAIN/training/usecase/ExerciseService.java`, `DOMAIN_TEST/training/ExerciseServiceTest.java`
- [ ] T055 [US4] Ekran biblioteki z polem wyszukiwania i filtrami (chipy) w `TR/ui/exercise/ExerciseListFragment.java`, `TR/ui/exercise/ExerciseListViewModel.java`, `TR_RES/layout/fragment_exercise_list.xml`
- [ ] T056 [US4] Formularz własnego ćwiczenia (nazwa, partia, sprzęt, typ wg data-model.md: Exercise.muscleGroup, Exercise.equipment, Exercise.type) w `TR/ui/exercise/ExerciseEditFragment.java`, `TR_RES/layout/fragment_exercise_edit.xml`
- [ ] T057 [US4] Podłącz ekran biblioteki jako wybór ćwiczenia w aktywnym treningu i w edycji treningu (zastępuje prostą listę z T029 i T048) w `TR/ui/session/ActiveSessionFragment.java`, `TR/ui/workout/WorkoutEditFragment.java`

---

## Phase 6: User Story 5 - Kopia zapasowa (Priority: P2)

**Goal**: eksport i import pełnych danych do/z pliku JSON

**Independent Test**: quickstart.md scenariusze 10–11

- [ ] T058 [P] [US5] Testy JUnit 5 wg contracts/backup-format.md: odrzucenie nowszej `formatVersion`, uszkodzony plik bez zmian w danych, pomijanie nieznanej sekcji modułu, scalanie po `id`/`updatedAt`, podwójny import bez duplikatów w `DOMAIN_TEST/backup/BackupServiceTest.java`
- [ ] T059 [US5] `BackupService` w `domain`: budowa pliku z sekcji modułów, walidacja całości przed zapisem, scalanie po `id`/`updatedAt` (contracts/backup-format.md, zasady 1–6) w `DOMAIN/backup/BackupService.java`, `DOMAIN/backup/BackupFile.java`; import w jednej transakcji Room przez adapter w `BACKUP/RoomBackupTransaction.java`
- [ ] T060 [US5] Eksport i import sekcji `core` (UserProfile) w `BACKUP/CoreBackupSection.java`
- [ ] T061 [US5] Prawdziwe `exportBackup`, `validateBackup`, `importBackup` w `TrainingModule` dla wszystkich encji modułu (z rekordami `deleted: true`) w `TR/TrainingModule.java`, `TR/backup/TrainingBackupMapper.java`
- [ ] T062 [US5] Ekran kopii zapasowej z zapisem/odczytem przez Storage Access Framework (`ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`), domyślna nazwa pliku i komunikaty błędów po polsku w `APP/backup/BackupFragment.java`, `android/app/src/main/res/layout/fragment_backup.xml`

---

## Phase 7: User Story 3 - Historia i postępy (Priority: P3)

**Goal**: historia, wykresy postępu, rekordy osobiste, regularność

**Independent Test**: quickstart.md scenariusze 7–8

- [x] T063 [P] [US3] Testy JUnit 5: 1RM wzorem Epleya (1 powtórzenie = ciężar, zakres 1–12) i wykrywanie rekordów (data-model.md: Wartości wyliczane, rekordy osobiste) w `DOMAIN_TEST/training/OneRepMaxTest.java`, `DOMAIN_TEST/training/PersonalRecordsTest.java`
- [x] T064 [P] [US3] `OneRepMaxCalculator` (research.md punkt 9) w `DOMAIN/training/stats/OneRepMaxCalculator.java`
- [ ] T065 [US3] `PersonalRecordsCalculator` i zapytania maksimów per ćwiczenie w `DOMAIN/training/stats/PersonalRecordsCalculator.java`, `TR/data/session/WorkoutSetDao.java`
- [ ] T066 [US3] Oznaczanie nowych rekordów w podsumowaniu sesji (uzupełnia T031) w `TR/ui/session/SessionSummaryFragment.java`
- [ ] T067 [US3] Historia: lista i kalendarz sesji, szczegóły sesji w `TR/ui/history/HistoryFragment.java`, `TR/ui/history/SessionDetailFragment.java`, `TR_RES/layout/fragment_history.xml`, `TR_RES/layout/fragment_session_detail.xml`
- [ ] T068 [US3] Wykres postępu ćwiczenia (maks. ciężar, szacowany 1RM, objętość; MPAndroidChart, jednostki z profilu) w `TR/ui/progress/ExerciseProgressFragment.java`, `TR_RES/layout/fragment_exercise_progress.xml`
- [ ] T069 [US3] Lista rekordów osobistych i regularność (treningi w tygodniu/miesiącu) w `TR/ui/progress/RecordsFragment.java`, `TR_RES/layout/fragment_records.xml`

---

## Phase 8: Polish & sprawy przekrojowe

- [ ] T070 [P] Przegląd obsługi jedną ręką i rozmiarów przycisków na ekranach treningu w `TR_RES/layout/`
- [ ] T071 [P] Pomiar zimnego startu < 2 s (SC-002) i ewentualne opóźnienie inicjalizacji w `APP/TreningApplication.java`
- [ ] T072 Konfiguracja podpisanego release APK (keystore poza repozytorium, `signingConfigs` z zmiennych środowiskowych) i instrukcja instalacji dla przyjaciół w `android/app/build.gradle`, `docs/instalacja-apk.md`
- [ ] T073 Przejście wszystkich scenariuszy z quickstart.md w trybie samolotowym i zapis wyników w `specs/001-modul-trening/quickstart.md`

---

## Dependencies & Execution Order

### Kolejność faz

- **Setup (1)** → **Foundational (2)** → **US1 (3)** → **US2 (4)** = MVP → pozostałe → **Polish (8)**
- **US1 (3)** zależy tylko od fazy 2
- **US2 (4)** zależy od fazy 2; T051 rozszerza US1 (T026, T029). Testy i logika w `domain` (T034–T036, T041–T043) można robić równolegle z US1, bo to czysta Java testowana na PC
- **US4 (5)** zależy od fazy 2; ostatnie zadanie fazy podłącza bibliotekę do T029 i T048
- **US5 (6)** zależy od fazy 2; pełny eksport wymaga encji z US1 i US2
- **US3 (7)** wymaga danych z US1 (WorkoutSet)

```text
Setup → Foundational → US1 → US2 (MVP) ─┬─▶ US4
                                       ├─▶ US5
                                       └─▶ US3 → Polish
```

### W ramach scenariusza

Testy `domain` (na PC) → model i logika `domain` → encje Room i adaptery portów → ekrany → integracja z pulpitem.

## Parallel Example

```text
# Faza 2, równolegle:
T009 SyncEntity   T010 UnitConverter   T011 FeatureModule   T013 repozytoria w pamięci   T018 ekran profilu

# US1 i silniki US2 równolegle (różne pakiety, czysta Java):
T021, T023, T024, T027, T028 (US1)   T034–T036, T041–T043 (US2)

# Po MVP równolegle: US4, US5, US3
```

## Implementation Strategy

1. **MVP:** fazy 1–4 (T001–T052): trening na siłowni i plan w kalendarzu z progresją
   i przesuwaniem. Sprawdzić quickstart.md 2–6e, zbudować pierwszy APK dla siebie.
2. **Wersja dla przyjaciół:** + US4 i US5 (kopia zapasowa jest konieczna przed przekazaniem
   APK innym, bo nie ma serwera).
3. **Pełne MVP:** + US3 i faza 8, podpisany APK (FR-017).
4. Po każdej fazie: PR, zielone CI, scalenie do `main`.
