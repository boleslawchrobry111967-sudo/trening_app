# Data Model: Moduł Trening (MVP)

Wspólne pola każdej encji (zasada V konstytucji):

| Pole | Typ | Opis |
|---|---|---|
| `id` | String (UUID v4) | nadawany na urządzeniu, klucz główny |
| `updatedAt` | long (epoch ms) | czas ostatniej zmiany |
| `deleted` | boolean | znacznik usunięcia (soft delete); zapytania domyślnie pomijają `deleted = 1` |

Ciężar zawsze w kilogramach (`double`), czas w sekundach (`int`), daty jako epoch ms.

## UserProfile (rdzeń, `core:database`)

| Pole | Typ | Walidacja |
|---|---|---|
| `name` | String | 1–50 znaków |
| `unit` | enum `KG` / `LB` | domyślnie `KG` |
| `bodyWeightKg` | Double? | > 0, opcjonalne |

Jeden rekord na urządzeniu.

## Exercise

| Pole | Typ | Walidacja |
|---|---|---|
| `name` | String | 1–80 znaków, unikalna wśród nieusuniętych (bez rozróżniania wielkości liter) |
| `muscleGroup` | enum (`CHEST`, `BACK`, `LEGS`, `SHOULDERS`, `ARMS`, `CORE`, `FULL_BODY`) | wymagane |
| `equipment` | enum (`BARBELL`, `DUMBBELL`, `MACHINE`, `CABLE`, `BODYWEIGHT`, `KETTLEBELL`, `OTHER`) | wymagane |
| `type` | enum `WEIGHT` / `BODYWEIGHT` / `TIME` | wymagane |
| `key` | String? | stały klucz ćwiczenia wbudowanego (np. `bench-press`), używany w szablonach JSON; `null` dla własnych |
| `custom` | boolean | `false` dla ćwiczeń wbudowanych |

Ćwiczeń wbudowanych nie można edytować; usunięcie ćwiczenia użytego w historii to tylko
soft delete, więc historia pozostaje czytelna.

## Workout (trening w bibliotece)

| Pole | Typ | Walidacja |
|---|---|---|
| `name` | String | 1–60 znaków, np. „A Push” |
| `description` | String? | do 500 znaków |

Relacja: 1 → N `WorkoutExercise`. Kopiowanie tworzy nowy trening z nowymi UUID pozycji.
Trening może należeć do wielu planów.

## WorkoutExercise (ćwiczenie w treningu)

| Pole | Typ | Walidacja |
|---|---|---|
| `workoutId` | String (FK) | wymagane |
| `exerciseId` | String (FK) | wymagane |
| `position` | int | ≥ 0, unikalne w treningu |
| `restSec` | int | 0–600, domyślnie 90 |
| `progressionType` | enum `TABLE` / `LINEAR` / `PERCENT` | wymagane |
| `progression` | String (JSON) | struktura wg contracts/plan-template-format.md, sekcja „progresja” |

Typy progresji:
- `TABLE`: lista sesji, każda z listą serii (sesja 1 = A1, sesja 2 = A2…).
- `LINEAR`: serie startowe + `incrementKg` na sesję (opcjonalnie co N sesji).
- `PERCENT`: lista sesji z seriami w % maksa treningowego; ciężar = % × maks, zaokrąglony
  do `roundingKg` (domyślnie 2,5 kg).

## PlanTemplate (szablon planu)

| Pole | Typ | Walidacja |
|---|---|---|
| `name` | String | 1–60 znaków |
| `description` | String? | do 1000 znaków |
| `cycle` | String (JSON: lista) | ≥ 1 element; element = `workoutId` albo `REST` |
| `durationCycles` | Integer? | ≥ 1; `null` = bez końca |
| `onEnd` | enum `STOP` / `REPEAT` / `REPEAT_WITH_INCREMENT` | wymagane |
| `onEndIncrementKg` | Double? | > 0, wymagane dla `REPEAT_WITH_INCREMENT` |
| `builtIn` | boolean | szablony wbudowane (Push Pull, 5x5, 5/3/1) |

## TrainingMax (maks treningowy)

| Pole | Typ | Walidacja |
|---|---|---|
| `exerciseId` | String (FK) | unikalne wśród nieusuniętych |
| `weightKg` | double | > 0 |

Używany przez progresję `PERCENT`. Zmiana przelicza tylko przyszłe sesje.

## ActivePlan (aktywny plan)

| Pole | Typ | Walidacja |
|---|---|---|
| `planTemplateId` | String (FK) | wymagane |
| `startDate` | LocalDate (epoch day) | wymagane |
| `status` | enum `ACTIVE` / `FINISHED` / `CANCELLED` | najwyżej jeden `ACTIVE` |

## ScheduledWorkout (zaplanowany trening w kalendarzu)

| Pole | Typ | Walidacja |
|---|---|---|
| `activePlanId` | String (FK) | wymagane |
| `workoutId` | String (FK) | wymagane |
| `round` | int | ≥ 1, numer powtórzenia planu (przyrost ciężaru przy `REPEAT_WITH_INCREMENT`) |
| `sessionIndex` | int | ≥ 1, numer wykonania danego treningu w rundzie (A1, A2…) |
| `sequence` | int | ≥ 0, pozycja w całym harmonogramie |
| `date` | LocalDate (epoch day) | wymagane |
| `gapBeforeDays` | int | ≥ 0, liczba dni przerwy przed tym treningiem wynikająca z cyklu |
| `status` | enum `PLANNED` / `DONE` | wymagane |
| `sessionId` | String? (FK) | wykonana sesja, gdy `DONE` |

Przesuwanie (FR-006c): jeśli najbliższy `PLANNED` ma `date` < dziś, wszystkie `PLANNED`
od niego w górę przesuwają się tak, by on wypadał dziś, a każdy kolejny zachował
`gapBeforeDays`. Ręczne przeniesienie treningu na dzień D przelicza w ten sam sposób
wszystkie kolejne `PLANNED`. Wykonane (`DONE`) nigdy się nie przesuwają.

Harmonogram jest generowany z wyprzedzeniem (np. 8 tygodni lub do końca planu)
i dogenerowywany przy otwarciu aplikacji.

## PlannedSet (zaplanowana seria)

| Pole | Typ | Walidacja |
|---|---|---|
| `scheduledWorkoutId` | String (FK) | wymagane |
| `exerciseId` | String (FK) | wymagane |
| `exerciseOrder` | int | ≥ 0 |
| `setNumber` | int | ≥ 1 |
| `reps` | Integer? | 1–100 |
| `durationSec` | Integer? | > 0 (dla `TIME`) |
| `weightKg` | Double? | ≥ 0, wyliczone z progresji |
| `rir` | Integer? | 0–5 |
| `amrap` | boolean | „ile się da” |
| `manuallyEdited` | boolean | `true` po ręcznej poprawce; przeliczenie progresji go nie nadpisuje |

## WorkoutSession

| Pole | Typ | Walidacja |
|---|---|---|
| `startedAt` | long | wymagane |
| `endedAt` | Long? | ≥ `startedAt` |
| `scheduledWorkoutId` | String? (FK) | zaplanowany trening z kalendarza; `null` = trening od zera |
| `note` | String? | do 1000 znaków |

Stany:

```text
IN_PROGRESS (endedAt = null) ──zakończ──▶ FINISHED (endedAt ustawione)
      │
      └──porzuć──▶ deleted = true
```

Najwyżej jedna sesja `IN_PROGRESS` naraz. Po zamknięciu aplikacji przez system sesja
`IN_PROGRESS` jest wznawiana przy następnym uruchomieniu.

## WorkoutSet

| Pole | Typ | Walidacja |
|---|---|---|
| `sessionId` | String (FK) | wymagane |
| `exerciseId` | String (FK) | wymagane |
| `exerciseOrder` | int | kolejność ćwiczenia w sesji |
| `setNumber` | int | ≥ 1 |
| `reps` | Integer? | 1–100; wymagane dla `WEIGHT`/`BODYWEIGHT` |
| `weightKg` | Double? | ≥ 0; wymagane dla `WEIGHT`, dodatkowe obciążenie dla `BODYWEIGHT` |
| `durationSec` | Integer? | > 0; wymagane dla `TIME` |
| `rir` | Integer? | 0–5, faktyczne powtórzenia w zapasie |
| `plannedSetId` | String? (FK) | zaplanowana seria, którą odhaczono |
| `note` | String? | do 200 znaków |
| `completedAt` | long | czas zapisu serii |

## Wartości wyliczane (nie są zapisywane w bazie)

- **Objętość serii** = `reps × weightKg` (dla `BODYWEIGHT` z obciążeniem tylko obciążenie).
- **Szacowany 1RM** = wzór Epleya (research.md, punkt 9).
- **Rekordy osobiste** na ćwiczenie: maks. ciężar, maks. szacowany 1RM, maks. objętość serii,
  maks. czas (dla `TIME`). Liczone zapytaniem z `WorkoutSet` przy zakończeniu sesji;
  nowa seria jest rekordem, gdy przekracza dotychczasowe maksimum z innych sesji.
- **Podpowiedź serii**: w treningu z planu = `PlannedSet`; w treningu od zera = seria o tym samym `setNumber` z ostatniej zakończonej sesji z tym ćwiczeniem.
- **Status ćwiczenia** (odhaczone) = wszystkie jego serie w sesji zapisane albo odhaczone ręcznie.

## Indeksy

- `WorkoutSet(sessionId)`, `WorkoutSet(exerciseId, completedAt)`: historia i wykresy.
- `WorkoutSession(startedAt)`: lista i kalendarz.
- `WorkoutExercise(workoutId, position)`.
- `ScheduledWorkout(activePlanId, sequence)`, `ScheduledWorkout(date)`: kalendarz i przesuwanie.
- `PlannedSet(scheduledWorkoutId)`.
