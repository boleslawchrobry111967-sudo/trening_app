# Kontrakt: format pliku kopii zapasowej

Plik JSON w kodowaniu UTF-8, domyślna nazwa `trening-kopia-RRRR-MM-DD.json`.

```json
{
  "format": "trening-app-backup",
  "formatVersion": 1,
  "appVersion": "1.0.0",
  "exportedAt": 1764428400000,
  "modules": {
    "core": {
      "userProfile": { "id": "…", "updatedAt": 0, "deleted": false, "name": "Bolesław", "unit": "KG", "bodyWeightKg": 85.0 }
    },
    "training": {
      "exercises": [],
      "workouts": [],
      "workoutExercises": [],
      "planTemplates": [],
      "trainingMaxes": [],
      "activePlans": [],
      "scheduledWorkouts": [],
      "plannedSets": [],
      "workoutSessions": [],
      "workoutSets": []
    }
  }
}
```

Pola obiektów odpowiadają 1:1 encjom z [data-model.md](../data-model.md), łącznie z rekordami
oznaczonymi `deleted: true`.

## Zasady

1. **Moduły:** każdy moduł funkcjonalny zapisuje własną sekcję w `modules` pod swoim
   identyfikatorem (zob. [feature-module.md](./feature-module.md)). Nieznane sekcje są przy
   imporcie pomijane bez błędu, co pozwala dodać moduł „diet” bez zmiany formatu.
2. **Wersja:** `formatVersion` wyższy niż obsługiwany przez aplikację → import odrzucony
   z komunikatem „Kopia pochodzi z nowszej wersji aplikacji. Zaktualizuj aplikację.”
3. **Walidacja przed zapisem:** cały plik jest parsowany i sprawdzany (pola wymagane, zakresy,
   istnienie kluczy obcych) zanim cokolwiek trafi do bazy. Błąd → brak zmian w danych.
4. **Tryb importu:** scalanie po `id`; przy konflikcie wygrywa rekord z większym `updatedAt`.
   Import tej samej kopii dwa razy nie tworzy duplikatów.
5. **Transakcja:** zapis całego importu w jednej transakcji Room.
6. **Eksport** zawiera wszystkie dane, także ćwiczenia wbudowane (ze stałymi UUID).
