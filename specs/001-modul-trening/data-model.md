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
| `custom` | boolean | `false` dla ćwiczeń wbudowanych |

Ćwiczeń wbudowanych nie można edytować; usunięcie ćwiczenia użytego w historii to tylko
soft delete, więc historia pozostaje czytelna.

## WorkoutTemplate

| Pole | Typ | Walidacja |
|---|---|---|
| `name` | String | 1–60 znaków |
| `description` | String? | do 500 znaków |

Relacja: 1 → N `TemplateItem`. Kopiowanie tworzy nowy szablon z nowymi UUID pozycji.

## TemplateItem

| Pole | Typ | Walidacja |
|---|---|---|
| `templateId` | String (FK) | wymagane |
| `exerciseId` | String (FK) | wymagane |
| `position` | int | ≥ 0, unikalne w szablonie |
| `plannedSets` | int | 1–20 |
| `plannedReps` | Integer? | 1–100 (dla `WEIGHT`/`BODYWEIGHT`) |
| `plannedWeightKg` | Double? | ≥ 0 |
| `plannedDurationSec` | Integer? | > 0 (dla `TIME`) |
| `restSec` | int | 0–600, domyślnie 90 |

## WeeklyPlan i PlanDay

`WeeklyPlan`: `name` (1–60 znaków), `active` (boolean, najwyżej jeden aktywny plan).

`PlanDay`: `planId` (FK), `dayOfWeek` (1 = poniedziałek … 7 = niedziela), `templateId` (FK).
Jeden dzień może mieć najwyżej jeden szablon. Ekran główny pokazuje szablon z aktywnego
planu dla bieżącego dnia jako „Dzisiejszy trening”.

## WorkoutSession

| Pole | Typ | Walidacja |
|---|---|---|
| `startedAt` | long | wymagane |
| `endedAt` | Long? | ≥ `startedAt` |
| `templateId` | String? (FK) | szablon źródłowy, opcjonalny |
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
| `rpe` | Double? | 1–10, krok 0,5 |
| `note` | String? | do 200 znaków |
| `completedAt` | long | czas zapisu serii |

## Wartości wyliczane (nie są zapisywane w bazie)

- **Objętość serii** = `reps × weightKg` (dla `BODYWEIGHT` z obciążeniem tylko obciążenie).
- **Szacowany 1RM** = wzór Epleya (research.md, punkt 9).
- **Rekordy osobiste** na ćwiczenie: maks. ciężar, maks. szacowany 1RM, maks. objętość serii,
  maks. czas (dla `TIME`). Liczone zapytaniem z `WorkoutSet` przy zakończeniu sesji;
  nowa seria jest rekordem, gdy przekracza dotychczasowe maksimum z innych sesji.
- **Podpowiedź serii**: seria o tym samym `setNumber` z ostatniej zakończonej sesji z tym ćwiczeniem.

## Indeksy

- `WorkoutSet(sessionId)`, `WorkoutSet(exerciseId, completedAt)`: historia i wykresy.
- `WorkoutSession(startedAt)`: lista i kalendarz.
- `TemplateItem(templateId, position)`.
