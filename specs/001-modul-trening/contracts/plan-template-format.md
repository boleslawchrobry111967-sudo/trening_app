# Kontrakt: format szablonu planu treningowego (JSON)

Szablon planu to plik JSON (UTF-8), który da się wczytać, zapisać i udostępnić jako plik.
Wbudowane szablony (Push Pull, 5x5, 5/3/1) leżą w zasobach modułu w tym samym formacie
(`feature/training/src/main/res/raw/plan_*.json`). Klucze są po angielsku, żeby pokrywały się
z modelem danych ([data-model.md](../data-model.md)); nazwy i opisy są po polsku.

```json
{
  "format": "trening-plan",
  "formatVersion": 1,
  "name": "Push Pull",
  "description": "Dwa treningi: A push, B pull",
  "trainingMaxes": { "bench-press": 120 },
  "cycle": ["A", "REST", "B", "REST", "REST"],
  "durationCycles": 6,
  "onEnd": { "action": "REPEAT_WITH_INCREMENT", "incrementKg": 2.5 },
  "workouts": {
    "A": {
      "name": "A Push",
      "exercises": [
        {
          "exercise": "bench-press",
          "restSec": 180,
          "progression": {
            "type": "TABLE",
            "sessions": [
              { "sets": [ { "reps": 6, "weightKg": 100, "rir": 2 } ], "repeatSets": 3 },
              { "sets": [ { "reps": 4, "weightKg": 105, "rir": 2 } ], "repeatSets": 3 },
              { "sets": [ { "reps": 2, "weightKg": 110, "rir": 1 } ], "repeatSets": 3 },
              { "sets": [ { "reps": 5, "weightKg": 105, "rir": 2 } ], "repeatSets": 3 },
              { "sets": [ { "reps": 3, "weightKg": 110, "rir": 1 } ], "repeatSets": 3 },
              { "sets": [ { "reps": 2, "weightKg": 115, "rir": 0 } ], "repeatSets": 3 }
            ]
          }
        }
      ]
    },
    "B": {
      "name": "B Pull",
      "exercises": [
        {
          "exercise": "deadlift",
          "progression": {
            "type": "LINEAR",
            "start": { "sets": [ { "reps": 5, "weightKg": 120, "rir": 2 } ], "repeatSets": 5 },
            "incrementKg": 2.5,
            "everySessions": 1
          }
        },
        {
          "exercise": "barbell-row",
          "progression": {
            "type": "PERCENT",
            "roundingKg": 2.5,
            "sessions": [
              { "sets": [ { "reps": 5, "percent": 65 }, { "reps": 5, "percent": 75 }, { "reps": 5, "percent": 85, "amrap": true } ] },
              { "sets": [ { "reps": 3, "percent": 70 }, { "reps": 3, "percent": 80 }, { "reps": 3, "percent": 90, "amrap": true } ] }
            ]
          }
        }
      ]
    }
  }
}
```

## Pola

| Pole | Opis |
|---|---|
| `cycle` | kolejność treningów (klucze z `workouts`) i dni przerwy `REST`; dowolna długość |
| `durationCycles` | ile razy przejść cykl; brak = bez końca |
| `onEnd.action` | `STOP` / `REPEAT` / `REPEAT_WITH_INCREMENT` (+ `incrementKg`) |
| `trainingMaxes` | podpowiedź maksów treningowych dla bojów liczonych w % maksa; przy starcie planu użytkownik je potwierdza lub zmienia (FR-006e) |
| `exercise` | identyfikator ćwiczenia z biblioteki (stały klucz ćwiczeń wbudowanych) albo nazwa; nieznane → nowe ćwiczenie własne |
| `sets[]` | każda seria osobno: `reps` lub `durationSec`, `weightKg` lub `percent`, `rir`, `amrap` |
| `repeatSets` | skrót: powtórz listę `sets` N razy (np. 3 serie po 6 × 100) |

## Progresja

- **`TABLE`**: sesja *n* treningu (A*n*) bierze `sessions[n-1]`. Gdy sesji w planie jest więcej
  niż wpisów, tabela zaczyna się od początku.
- **`LINEAR`**: sesja *n* = `start` + `incrementKg` × ⌊(n−1) / `everySessions`⌋.
- **% maksa w `TABLE` i `LINEAR`** (decyzja Bolesława 2026-11-29): seria może mieć `percent`
  zamiast `weightKg`; ciężar = `percent` × maks, zaokrąglony do 2,5 kg, a w `LINEAR` przyrost
  liczy się od tak wyliczonego startu. Dzięki temu cały plan (np. Push Pull, 5x5) liczy się
  od maksów podanych przy starcie.
- **`PERCENT`**: sesja *n* bierze `sessions[(n-1) mod len]`; ciężar = `percent` × maks
  treningowy, zaokrąglony do `roundingKg`. Po każdym przejściu listy maks może wzrosnąć
  o `onEnd.incrementKg` (5/3/1).
- Wynik zawsze trafia do `PlannedSet` i może być ręcznie poprawiony (`manuallyEdited`);
  przeliczenie (zmiana maksa, nowa runda planu) nie nadpisuje poprawek ani wykonanych treningów.

## Walidacja przy wczytywaniu

1. `format` = `trening-plan`, `formatVersion` ≤ obsługiwanej; inaczej komunikat
   „Szablon pochodzi z nowszej wersji aplikacji”.
2. Każdy element `cycle` jest kluczem w `workouts` albo `REST`; cykl ma co najmniej jeden trening.
3. Każda seria ma `reps` albo `durationSec` i najwyżej jedno z `weightKg` / `percent`.
4. Seria w `percent` wymaga maksa treningowego dla ćwiczenia: z pliku jako podpowiedź albo wpisanego przy starcie planu.
5. Błąd → szablon odrzucony w całości, istniejące dane bez zmian.
