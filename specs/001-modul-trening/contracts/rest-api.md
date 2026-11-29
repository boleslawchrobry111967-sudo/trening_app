# Kontrakt (szkic): przyszłe REST API

Status: **szkic na etap 2** (decyzja Bolesława z 2026-11-29: REST dopiero w etapie 2).
Każdy endpoint odpowiada jednemu przypadkowi użycia z `domain/.../training/usecase/`, więc
aplikacja Android i serwer korzystają z tej samej logiki. Wersja 1 aplikacji nie wysyła
żadnych żądań (zasada I).

- Bazowy adres: `/api/v1`
- Format: JSON, pola jak w [data-model.md](../data-model.md); identyfikatory to UUID z urządzenia
- Daty: `YYYY-MM-DD`, czas: ISO 8601
- Błędy: `{ "error": "kod", "message": "opis po polsku", "details": [...] }`
- Uwierzytelnianie (etap 2): JWT; w trybie lokalnym (uruchomienie na PC) brak

## Ćwiczenia

| Metoda | Ścieżka | Przypadek użycia |
|---|---|---|
| GET | `/exercises?query=&muscleGroup=&equipment=` | wyszukiwanie i filtrowanie |
| POST | `/exercises` | dodanie ćwiczenia własnego |
| PUT / DELETE | `/exercises/{id}` | edycja / soft delete ćwiczenia własnego |

## Treningi i szablony planów

| Metoda | Ścieżka | Przypadek użycia |
|---|---|---|
| GET, POST | `/workouts` | lista / utworzenie treningu |
| GET, PUT, DELETE | `/workouts/{id}` | szczegóły / edycja / usunięcie |
| POST | `/workouts/{id}/copy` | kopia treningu |
| GET, POST | `/plan-templates` | lista / utworzenie szablonu |
| POST | `/plan-templates/import` | wczytanie JSON wg [plan-template-format.md](./plan-template-format.md) |
| GET | `/plan-templates/{id}/export` | zapis szablonu do JSON |
| GET, PUT | `/training-maxes` | maksy treningowe |

## Plan aktywny i kalendarz

| Metoda | Ścieżka | Przypadek użycia |
|---|---|---|
| POST | `/active-plan` | aktywacja planu `{ planTemplateId, startDate }` |
| GET | `/calendar?from=&to=` | zaplanowane treningi w zakresie dat |
| GET | `/scheduled-workouts/{id}` | szczegóły z zaplanowanymi seriami |
| POST | `/scheduled-workouts/{id}/move` | ręczne przeniesienie `{ date }` |
| PATCH | `/planned-sets/{id}` | ręczna poprawka serii (`manuallyEdited`) |
| POST | `/schedule/shift-overdue` | przesunięcie zaległych (normalnie wywoływane automatycznie) |

## Sesje treningowe

| Metoda | Ścieżka | Przypadek użycia |
|---|---|---|
| POST | `/sessions` | start `{ scheduledWorkoutId? }` |
| GET | `/sessions/current` | trwająca sesja |
| POST | `/sessions/{id}/sets` | zapis / odhaczenie serii z faktycznym wykonaniem |
| POST | `/sessions/{id}/finish` | odhaczenie całego treningu, zwraca podsumowanie |
| GET | `/sessions?from=&to=` | historia |

## Postępy i dane

| Metoda | Ścieżka | Przypadek użycia |
|---|---|---|
| GET | `/exercises/{id}/progress` | punkty wykresu: maks. ciężar, 1RM, objętość |
| GET | `/records` | rekordy osobiste |
| GET | `/backup` / POST `/backup` | eksport / import wg [backup-format.md](./backup-format.md) |

Pełna specyfikacja OpenAPI powstanie razem z serwerem (`backend/`, springdoc-openapi).
