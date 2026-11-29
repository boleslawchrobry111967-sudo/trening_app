---
description: "Lista zadań modułu Trening (MVP)"
---

# Tasks: Moduł Trening (MVP)

**Input**: Dokumenty projektowe z `specs/001-modul-trening/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Tests**: plan.md i konstytucja wymagają testów w CI, więc zadania obejmują testy JUnit 5 dla logiki
(`domain/`, kopia zapasowa) i testy instrumentalne Room dla DAO. Testy UI (Espresso) tylko dla ścieżki US1.

**Organization**: zadania pogrupowane według scenariuszy użytkownika ze spec.md.

## Format: `[ID] [P?] [Story] Opis`

- **[P]**: można robić równolegle (inne pliki, brak zależności od niedokończonych zadań)
- **[Story]**: scenariusz ze spec.md (US1–US5)

## Konwencje ścieżek

Skróty używane w zadaniach (pełne ścieżki od katalogu głównego repozytorium):

- `APP` = `android/app/src/main/java/pl/trening/app`
- `COMMON` = `android/core/common/src/main/java/pl/trening/core/common`
- `DB` = `android/core/database/src/main/java/pl/trening/core/database`
- `BACKUP` = `android/core/backup/src/main/java/pl/trening/core/backup`
- `CUI` = `android/core/ui/src/main/java/pl/trening/core/ui`
- `TR` = `android/feature/training/src/main/java/pl/trening/feature/training`
- `TR_RES` = `android/feature/training/src/main/res`
- `TR_TEST` = `android/feature/training/src/test/java/pl/trening/feature/training`
- `TR_ATEST` = `android/feature/training/src/androidTest/java/pl/trening/feature/training`

---

## Phase 1: Setup (wspólna infrastruktura)

**Purpose**: szkielet projektu Gradle zgodny z plan.md

- [ ] T001 Utwórz projekt Gradle w `android/` z modułami `app`, `core:common`, `core:database`, `core:backup`, `core:ui`, `feature:training` w `android/settings.gradle` i `android/build.gradle` (Gradle wrapper, Java 17, minSdk 26, aktualny targetSdk)
- [ ] T002 Zdefiniuj wersje bibliotek (AndroidX AppCompat, Fragment, Navigation, Lifecycle, Material 3, Room, Hilt, MPAndroidChart, Gson, JUnit 5, AndroidX Test, Espresso, desugaring) w `android/gradle/libs.versions.toml` zgodnie z research.md
- [ ] T003 [P] Skonfiguruj `build.gradle` każdego modułu: zależności tylko `feature:*` → `core:*` i `app` → wszystkie (contracts/feature-module.md, sekcja Zależności), ViewBinding, desugaring, JUnit 5 dla testów jednostkowych
- [ ] T004 [P] Dodaj workflow CI `.github/workflows/android.yml`: JDK 17, `./gradlew test assembleDebug` przy każdym PR i pushu do `main`
- [ ] T005 [P] Dodaj `android/.gitignore` (build/, .gradle/, local.properties, *.keystore)
- [ ] T006 [P] Ustaw motyw Material 3 z domyślnym trybem ciemnym, duże przyciski i polskie zasoby tekstowe w `android/core/ui/src/main/res/values/themes.xml` i `android/core/ui/src/main/res/values/strings.xml`
- [ ] T007 Utwórz `TreningApplication` z `@HiltAndroidApp` i `MainActivity` z `NavHostFragment` w `APP/TreningApplication.java`, `APP/MainActivity.java`, `android/app/src/main/AndroidManifest.xml` (bez uprawnienia INTERNET)

---

## Phase 2: Foundational (wymagane przed scenariuszami)

**Purpose**: rdzeń, baza, wspólne encje, kontrakt modułu

**⚠️ CRITICAL**: żaden scenariusz nie może się zacząć przed końcem tej fazy

- [ ] T008 [P] Utwórz klasę bazową `SyncEntity` z polami `id`, `updatedAt`, `deleted` (data-model.md: wspólne pola) i generator UUID w `COMMON/model/SyncEntity.java`, `COMMON/util/Ids.java`
- [ ] T009 [P] Utwórz enum `WeightUnit` i klasę `UnitConverter` (kg ↔ lb, zapis zawsze w kg; research.md punkt 10) w `COMMON/unit/WeightUnit.java`, `COMMON/unit/UnitConverter.java`
- [ ] T010 [P] Utwórz interfejs `FeatureModule` i klasę `DashboardTile` dokładnie wg contracts/feature-module.md w `COMMON/feature/FeatureModule.java`, `COMMON/feature/DashboardTile.java`
- [ ] T011 Utwórz encję `UserProfile` (data-model.md: UserProfile.name, UserProfile.unit, UserProfile.bodyWeightKg) i `UserProfileDao` w `DB/profile/UserProfile.java`, `DB/profile/UserProfileDao.java`
- [ ] T012 Utwórz `AppDatabase` (Room, wersja 1, eksport schematu do `android/core/database/schemas/`) z konwerterami typów enum i modułem Hilt `DatabaseModule` w `DB/AppDatabase.java`, `DB/Converters.java`, `DB/di/DatabaseModule.java`; encje modułu Trening rejestrowane w tej samej bazie
- [ ] T013 Utwórz encję `Exercise` (data-model.md: Exercise.name, Exercise.muscleGroup, Exercise.equipment, Exercise.type, Exercise.custom) z enumami `MuscleGroup`, `Equipment`, `ExerciseType` i `ExerciseDao` (zapytania pomijają `deleted = 1`) w `TR/data/exercise/`
- [ ] T014 Przygotuj plik ok. 60 wbudowanych ćwiczeń z polskimi nazwami i stałymi UUID w `TR_RES/raw/exercises_seed.json` oraz `ExerciseSeeder` wczytujący go w `RoomDatabase.Callback.onCreate` (research.md punkt 12) w `TR/data/exercise/ExerciseSeeder.java`
- [ ] T015 [P] Ekran pierwszego uruchomienia i ustawień profilu (imię, jednostki, opcjonalna masa ciała; walidacja wg data-model.md: UserProfile.name, UserProfile.bodyWeightKg) w `APP/profile/ProfileFragment.java`, `APP/profile/ProfileViewModel.java`, `android/app/src/main/res/layout/fragment_profile.xml`
- [ ] T016 Pulpit z kafelkami z `Set<FeatureModule>` (Hilt multibinding) w `APP/dashboard/DashboardFragment.java`, `APP/dashboard/DashboardViewModel.java`, `android/app/src/main/res/layout/fragment_dashboard.xml`
- [ ] T017 Rejestracja `TrainingModule implements FeatureModule` przez `@IntoSet` (na razie kafelek „Trening” bez planu, eksport/import jako zaślepki) i graf nawigacji modułu w `TR/TrainingModule.java`, `TR/di/TrainingHiltModule.java`, `TR_RES/navigation/nav_training.xml`

**Checkpoint**: aplikacja startuje offline, pokazuje profil i pulpit z kafelkiem Trening

---

## Phase 3: User Story 1 - Zapis treningu na siłowni (Priority: P1) 🎯 MVP

**Goal**: rozpoczęcie treningu od zera, zapis serii z podpowiedzią, minutnik przerwy, podsumowanie

**Independent Test**: quickstart.md scenariusze 2–5 w trybie samolotowym

### Tests for User Story 1

- [ ] T018 [P] [US1] Testy JUnit 5 obliczeń objętości serii i podsumowania sesji (data-model.md: Wartości wyliczane, objętość) w `TR_TEST/domain/SessionSummaryCalculatorTest.java`
- [ ] T019 [P] [US1] Test instrumentalny Room: zapis sesji i serii, jedna sesja IN_PROGRESS naraz, podpowiedź z ostatniej zakończonej sesji w `TR_ATEST/data/SessionDaoTest.java`

### Implementation for User Story 1

- [ ] T020 [P] [US1] Encja `WorkoutSession` (data-model.md: WorkoutSession.startedAt, WorkoutSession.endedAt, WorkoutSession.templateId, WorkoutSession.note; stany IN_PROGRESS/FINISHED/porzucona) i `WorkoutSessionDao` w `TR/data/session/`
- [ ] T021 [P] [US1] Encja `WorkoutSet` (data-model.md: WorkoutSet.sessionId, WorkoutSet.exerciseId, WorkoutSet.exerciseOrder, WorkoutSet.setNumber, WorkoutSet.reps, WorkoutSet.weightKg, WorkoutSet.durationSec, WorkoutSet.rpe, WorkoutSet.note, WorkoutSet.completedAt; pola wymagane zależnie od Exercise.type) z indeksami (data-model.md: Indeksy) i `WorkoutSetDao` w `TR/data/session/`
- [ ] T022 [US1] Zapytanie podpowiedzi serii (data-model.md: Wartości wyliczane, podpowiedź serii) w `TR/data/session/WorkoutSetDao.java`
- [ ] T023 [US1] `SessionRepository`: start sesji, dodanie ćwiczenia, zapis serii poza wątkiem UI, zakończenie, porzucenie (soft delete), wznowienie sesji IN_PROGRESS po restarcie w `TR/data/session/SessionRepository.java`
- [ ] T024 [P] [US1] `SessionSummaryCalculator` (czas, objętość, liczba serii) w `TR/domain/SessionSummaryCalculator.java`
- [ ] T025 [US1] Ekran aktywnego treningu: lista ćwiczeń sesji, wybór ćwiczenia z listy, karta serii z polami wypełnionymi podpowiedzią i przyciskiem „Zapisz serię” jako akcją główną (SC-001), pola zależne od typu ćwiczenia w `TR/ui/session/ActiveSessionFragment.java`, `TR/ui/session/ActiveSessionViewModel.java`, `TR_RES/layout/fragment_active_session.xml`, `TR_RES/layout/item_set.xml`
- [ ] T026 [US1] Minutnik przerwy: foreground service z odliczaniem w powiadomieniu i `AlarmManager.setExactAndAllowWhileIdle` jako zabezpieczenie końca przerwy, prośba o `POST_NOTIFICATIONS` (research.md punkt 6) w `TR/timer/RestTimerService.java`, `TR/timer/RestTimerAlarmReceiver.java`, `android/feature/training/src/main/AndroidManifest.xml`
- [ ] T027 [US1] Ekran podsumowania po treningu (czas, objętość, liczba serii; miejsce na rekordy z US3) w `TR/ui/session/SessionSummaryFragment.java`, `TR_RES/layout/fragment_session_summary.xml`
- [ ] T028 [US1] Kafelek pulpitu: „Rozpocznij trening” lub „Kontynuuj trening”, gdy jest sesja IN_PROGRESS, w `TR/TrainingModule.java`
- [ ] T029 [US1] Test Espresso ścieżki: start od zera → 3 serie → zakończenie → podsumowanie w `TR_ATEST/ui/RecordWorkoutFlowTest.java`

**Checkpoint**: MVP: można przeprowadzić i zapisać trening offline

---

## Phase 4: User Story 4 - Biblioteka ćwiczeń (Priority: P2)

**Goal**: przeglądanie, wyszukiwanie, filtrowanie i dodawanie własnych ćwiczeń

**Independent Test**: wyszukać „przysiad”, filtr „nogi”, dodać własne ćwiczenie i użyć go w treningu (spec.md, US4)

- [ ] T030 [P] [US4] Zapytania wyszukiwania po fragmencie nazwy (bez wielkości liter) i filtrowania po `muscleGroup`/`equipment` w `TR/data/exercise/ExerciseDao.java`
- [ ] T031 [US4] `ExerciseRepository`: dodanie własnego ćwiczenia z walidacją unikalności nazwy (data-model.md: Exercise.name), blokada edycji wbudowanych (Exercise.custom = false), usunięcie jako soft delete w `TR/data/exercise/ExerciseRepository.java`
- [ ] T032 [US4] Ekran biblioteki z polem wyszukiwania i filtrami (chipy) w `TR/ui/exercise/ExerciseListFragment.java`, `TR/ui/exercise/ExerciseListViewModel.java`, `TR_RES/layout/fragment_exercise_list.xml`
- [ ] T033 [US4] Formularz własnego ćwiczenia (nazwa, partia, sprzęt, typ wg data-model.md: Exercise.muscleGroup, Exercise.equipment, Exercise.type) w `TR/ui/exercise/ExerciseEditFragment.java`, `TR_RES/layout/fragment_exercise_edit.xml`
- [ ] T034 [US4] Podłącz ekran biblioteki jako wybór ćwiczenia w aktywnym treningu (zastępuje prostą listę z T025) w `TR/ui/session/ActiveSessionFragment.java`

---

## Phase 5: User Story 2 - Szablony i plan tygodniowy (Priority: P2)

**Goal**: szablony treningów, kopiowanie, plan tygodniowy, „Dzisiejszy trening” na pulpicie

**Independent Test**: quickstart.md scenariusz 6

- [ ] T035 [P] [US2] Encje `WorkoutTemplate` (data-model.md: WorkoutTemplate.name, WorkoutTemplate.description) i `TemplateItem` (data-model.md: TemplateItem.templateId, TemplateItem.exerciseId, TemplateItem.position, TemplateItem.plannedSets, TemplateItem.plannedReps, TemplateItem.plannedWeightKg, TemplateItem.plannedDurationSec, TemplateItem.restSec) z DAO w `TR/data/template/`
- [ ] T036 [P] [US2] Encje `WeeklyPlan` (data-model.md: WeeklyPlan.name, WeeklyPlan.active) i `PlanDay` (data-model.md: PlanDay.planId, PlanDay.dayOfWeek, PlanDay.templateId) z DAO w `TR/data/plan/`
- [ ] T037 [US2] Zwiększ wersję `AppDatabase` i dodaj migrację Room dla nowych tabel w `DB/AppDatabase.java`, `DB/migrations/Migration1To2.java` (pominąć, jeśli przed pierwszym wydaniem APK schemat jest jeszcze w wersji 1)
- [ ] T038 [US2] `TemplateRepository`: CRUD, kopiowanie z nowymi UUID pozycji, zmiana kolejności w `TR/data/template/TemplateRepository.java`
- [ ] T039 [US2] `PlanRepository`: jeden aktywny plan, najwyżej jeden szablon na dzień, zapytanie „szablon na dziś” w `TR/data/plan/PlanRepository.java`
- [ ] T040 [US2] Test JUnit 5 kopiowania szablonu (oryginał bez zmian) i wyboru szablonu na dziś w `TR_TEST/data/TemplateCopyTest.java`
- [ ] T041 [US2] Ekrany listy i edycji szablonu (dodawanie ćwiczeń z biblioteki, planowane wartości, przerwa) w `TR/ui/template/TemplateListFragment.java`, `TR/ui/template/TemplateEditFragment.java`, `TR_RES/layout/fragment_template_list.xml`, `TR_RES/layout/fragment_template_edit.xml`
- [ ] T042 [US2] Ekran planu tygodniowego (7 dni, wybór szablonu) w `TR/ui/plan/WeeklyPlanFragment.java`, `TR_RES/layout/fragment_weekly_plan.xml`
- [ ] T043 [US2] Start treningu z szablonu (ćwiczenia w kolejności, przerwa z `TemplateItem.restSec` dla minutnika) w `TR/data/session/SessionRepository.java` i `TR/ui/session/ActiveSessionViewModel.java`
- [ ] T044 [US2] Kafelek „Dzisiejszy trening: <nazwa szablonu>” w `TR/TrainingModule.java`

---

## Phase 6: User Story 5 - Kopia zapasowa (Priority: P2)

**Goal**: eksport i import pełnych danych do/z pliku JSON

**Independent Test**: quickstart.md scenariusze 10–11

- [ ] T045 [P] [US5] Testy JUnit 5 wg contracts/backup-format.md: odrzucenie nowszej `formatVersion`, uszkodzony plik bez zmian w danych, pomijanie nieznanej sekcji modułu, scalanie po `id`/`updatedAt`, podwójny import bez duplikatów w `android/core/backup/src/test/java/pl/trening/core/backup/BackupServiceTest.java`
- [ ] T046 [US5] `BackupService`: budowa pliku z `Set<FeatureModule>`, walidacja całości przed zapisem, import w jednej transakcji Room (contracts/backup-format.md, zasady 1–6) w `BACKUP/BackupService.java`, `BACKUP/BackupFile.java`
- [ ] T047 [US5] Eksport i import sekcji `core` (UserProfile) w `BACKUP/CoreBackupSection.java`
- [ ] T048 [US5] Prawdziwe `exportBackup`, `validateBackup`, `importBackup` w `TrainingModule` dla wszystkich encji modułu (z rekordami `deleted: true`) w `TR/TrainingModule.java`, `TR/backup/TrainingBackupMapper.java`
- [ ] T049 [US5] Ekran kopii zapasowej z zapisem/odczytem przez Storage Access Framework (`ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`), domyślna nazwa pliku i komunikaty błędów po polsku w `APP/backup/BackupFragment.java`, `android/app/src/main/res/layout/fragment_backup.xml`

---

## Phase 7: User Story 3 - Historia i postępy (Priority: P3)

**Goal**: historia, wykresy postępu, rekordy osobiste, regularność

**Independent Test**: quickstart.md scenariusze 7–8

- [ ] T050 [P] [US3] Testy JUnit 5: 1RM wzorem Epleya (1 powtórzenie = ciężar, zakres 1–12) i wykrywanie rekordów (data-model.md: Wartości wyliczane, rekordy osobiste) w `TR_TEST/domain/OneRepMaxTest.java`, `TR_TEST/domain/PersonalRecordsTest.java`
- [ ] T051 [P] [US3] `OneRepMaxCalculator` (research.md punkt 9) w `TR/domain/OneRepMaxCalculator.java`
- [ ] T052 [US3] `PersonalRecordsCalculator` i zapytania maksimów per ćwiczenie w `TR/domain/PersonalRecordsCalculator.java`, `TR/data/session/WorkoutSetDao.java`
- [ ] T053 [US3] Oznaczanie nowych rekordów w podsumowaniu sesji (uzupełnia T027) w `TR/ui/session/SessionSummaryFragment.java`
- [ ] T054 [US3] Historia: lista i kalendarz sesji, szczegóły sesji w `TR/ui/history/HistoryFragment.java`, `TR/ui/history/SessionDetailFragment.java`, `TR_RES/layout/fragment_history.xml`, `TR_RES/layout/fragment_session_detail.xml`
- [ ] T055 [US3] Wykres postępu ćwiczenia (maks. ciężar, szacowany 1RM, objętość; MPAndroidChart, jednostki z profilu) w `TR/ui/progress/ExerciseProgressFragment.java`, `TR_RES/layout/fragment_exercise_progress.xml`
- [ ] T056 [US3] Lista rekordów osobistych i regularność (treningi w tygodniu/miesiącu) w `TR/ui/progress/RecordsFragment.java`, `TR_RES/layout/fragment_records.xml`

---

## Phase 8: Polish & sprawy przekrojowe

- [ ] T057 [P] Przegląd obsługi jedną ręką i rozmiarów przycisków na ekranach treningu w `TR_RES/layout/`
- [ ] T058 [P] Pomiar zimnego startu < 2 s (SC-002) i ewentualne opóźnienie inicjalizacji w `APP/TreningApplication.java`
- [ ] T059 Konfiguracja podpisanego release APK (keystore poza repozytorium, `signingConfigs` z zmiennych środowiskowych) i instrukcja instalacji dla przyjaciół w `android/app/build.gradle`, `docs/instalacja-apk.md`
- [ ] T060 Przejście wszystkich scenariuszy z quickstart.md w trybie samolotowym i zapis wyników w `specs/001-modul-trening/quickstart.md`

---

## Dependencies & Execution Order

### Kolejność faz

- **Setup (1)** → **Foundational (2)** → scenariusze → **Polish (8)**
- **US1 (3)** zależy tylko od fazy 2: to MVP
- **US4 (4)** zależy od fazy 2; T034 wymaga T025 z US1
- **US2 (5)** zależy od fazy 2; T043 rozszerza US1 (T023, T025)
- **US5 (6)** zależy od fazy 2; pełny eksport wymaga encji z US1, US2 (w T048 eksportuje się tylko istniejące tabele)
- **US3 (7)** wymaga danych z US1 (WorkoutSet)

```text
Setup → Foundational → US1 ─┬─▶ US4
                            ├─▶ US2
                            ├─▶ US5
                            └─▶ US3 → Polish
```

### W ramach scenariusza

Testy → encje → DAO/repozytoria → logika `domain/` → ekrany → integracja z pulpitem.

## Parallel Example

```text
# Faza 2, równolegle:
T008 SyncEntity   T009 UnitConverter   T010 FeatureModule   T015 ekran profilu

# US1, równolegle:
T018 test podsumowania   T019 test DAO   T020 WorkoutSession   T021 WorkoutSet   T024 kalkulator

# Po US1 można prowadzić równolegle US4, US2, US5 i US3 (różne pakiety)
```

## Implementation Strategy

1. **MVP:** fazy 1–3 (T001–T029). Sprawdzić quickstart.md 2–5, zbudować pierwszy APK dla siebie.
2. **Wersja dla przyjaciół:** + US4, US2, US5 (kopia zapasowa jest konieczna przed przekazaniem
   APK innym, bo nie ma serwera).
3. **Pełne MVP:** + US3 i faza 8, podpisany APK (FR-017).
4. Po każdej fazie: PR, zielone CI, scalenie do `main`.
