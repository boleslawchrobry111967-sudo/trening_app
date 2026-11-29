<!--
Sync Impact Report
- Version: 1.0.2 → 1.1.0 (MINOR, 2026-11-29): nowa zasada VII „Rdzeń niezależny od platformy”
  (logika w czystej Javie, przyszłe REST API, uruchamianie i testy na PC).
- Version: 1.0.1 → 1.0.2 (PATCH, 2026-11-29): rozstrzygnięto P3, aplikacja Android w Javie.
- Version: 1.0.0 → 1.0.1 (PATCH, 2026-11-29): rozstrzygnięto P1, P2, P4, P6 w /speckit-clarify
  (brak współdzielenia w v1, Spring w etapie 2, jeden telefon, APK potem Google Play).
  Otwarte pozostaje P3 (Java/Kotlin) do decyzji w /speckit-plan.
- Poprzednio: (szablon) → 1.0.0
- Dodane zasady: I–VI (pierwsza ratyfikacja)
- Źródło: docs/zalozenia-aplikacji-treningowej.md v0.2
- Otwarte kwestie odłożone: P1 (współdzielenie), P2 (Spring w v1), P3 (Java/Kotlin), P4 (dystrybucja)
-->

# Trening App — Konstytucja

## Core Principles

### I. Offline-first (NIEPODWAŻALNE)

Każda funkcja modułu Trening MUSI działać bez dostępu do internetu. Dane są zapisywane
najpierw na telefonie (lokalna baza), a ewentualna synchronizacja z serwerem jest
dodatkiem, nigdy warunkiem działania. Brak zasięgu na siłowni nie może blokować
żadnej czynności użytkownika.

**Uzasadnienie:** aplikacja jest używana na siłowni, często bez zasięgu.

### II. Platforma modułowa

Aplikacja to rdzeń (`core`) plus niezależne moduły funkcjonalne (`feature-training`,
w przyszłości `feature-diet` itd.).
- Moduły zależą wyłącznie od rdzenia, nigdy od siebie nawzajem.
- Wymiana informacji między modułami odbywa się przez interfejsy zdefiniowane w rdzeniu.
- Dodanie nowego modułu NIE MOŻE wymagać zmian w istniejących modułach.
- Backend (gdy powstanie) jest modułowym monolitem z pakietami per obszar.

### III. Szybkość podczas treningu

Zapis serii MUSI wymagać 1–2 dotknięć, interfejs MUSI dać się obsłużyć jedną ręką
(duże przyciski, tryb ciemny). Aplikacja startuje w mniej niż 2 s i nie ma
odczuwalnych opóźnień w trakcie treningu. Funkcje, które spowalniają rejestrowanie
treningu, wymagają uzasadnienia.

### IV. Prywatność i własność danych

Dane użytkownika należą do niego i przechowywane są przede wszystkim na urządzeniu.
Użytkownik MUSI mieć możliwość eksportu i importu pełnej kopii swoich danych.
Jeśli powstanie serwer: wyłącznie HTTPS, bezpieczne przechowywanie haseł, możliwość
usunięcia konta wraz z danymi.

### V. Gotowość na synchronizację

Każdy rekord danych ma identyfikator UUID nadawany na urządzeniu, datę ostatniej
modyfikacji i znacznik usunięcia (soft delete). Dzięki temu dodanie synchronizacji
w etapie 2 nie wymaga migracji identyfikatorów ani przebudowy modelu.

### VI. Prostota i etapowanie

Najpierw działająca aplikacja offline (etap 1), potem serwer (etap 2), gdy pojawi się
realna potrzeba (wspólne dane, kilka urządzeń). Nie budujemy na zapas: każda
dodatkowa warstwa, biblioteka lub usługa musi wynikać z wymagania w specyfikacji.

### VII. Rdzeń niezależny od platformy

Cała logika biznesowa (plany, progresja, harmonogram i przesuwanie, rekordy, obliczenia,
szablony JSON, walidacja) MUSI leżeć w module `domain` w czystej Javie, bez zależności od
Androida, Room ani Springa. Dostęp do danych odbywa się przez interfejsy (porty) zdefiniowane
w `domain`; Android (Room) i w przyszłości serwer (Spring Boot + JPA) dostarczają ich
implementacje. Operacje udostępniane są jako przypadki użycia z prostymi obiektami
wejścia/wyjścia, które da się 1:1 wystawić jako REST API.
- `domain` MUSI się budować i przechodzić testy na PC (`gradlew test`), bez emulatora.
- Kod Androida zawiera tylko interfejs użytkownika, adaptery bazy i usługi systemowe.

**Uzasadnienie:** Bolesław chce w przyszłości REST API używalne w wielu miejscach oraz
testowanie i uruchamianie na PC.

## Ograniczenia techniczne

- **Platforma:** tylko Android, minimalnie Android 8.0 (API 26). iOS i wersja
  przeglądarkowa poza zakresem.
- **Ekosystem:** JVM. Aplikacja Android w Javie 17
  (decyzja P3), interfejs na widokach XML, baza lokalna Room (SQLite), architektura MVVM,
  budowanie Gradle wieloprojektowe.
- **Backend (etap 2):** Java 21 + Spring Boot 3, PostgreSQL, Flyway. Spring działa
  wyłącznie po stronie serwera, nigdy na telefonie. Spring Boot powstaje dopiero w
  etapie 2; wersja 1 nie ma serwera ani kont.
- **Użytkownicy:** mała zamknięta grupa (kilka–kilkanaście osób), bez publicznej
  dystrybucji. Każdy użytkownik ma własne dane na jednym telefonie,
  bez współdzielenia w v1. Dystrybucja: na start plik APK, później zamknięte testy
  Google Play.
- **Język interfejsu:** polski.

## Proces pracy

- Praca według Spec Kit: `/speckit-specify` → `/speckit-clarify` → `/speckit-plan` →
  `/speckit-tasks` → `/speckit-implement`.
- Każda funkcja ma własny katalog `specs/NNN-nazwa/` i własną gałąź.
- Specyfikacje, plany i dokumentacja pisane są po polsku.
- Kod trafia do `main` przez pull request; testy (JUnit 5, testy bazy Room,
  testy integracyjne Spring) muszą przechodzić w GitHub Actions.
- Otwarte pytania oznaczamy `[NEEDS CLARIFICATION: ...]` i rozstrzygamy przed
  planowaniem funkcji, której dotyczą.

## Governance

Konstytucja ma pierwszeństwo przed innymi ustaleniami. Każdy plan
(`/speckit-plan`) MUSI zawierać sprawdzenie zgodności z zasadami I–VII, a odstępstwa
muszą być opisane i uzasadnione. Zmiana konstytucji wymaga zgody właściciela
projektu (Bolesław), podbicia wersji (MAJOR: usunięcie lub zmiana zasady,
MINOR: nowa zasada lub sekcja, PATCH: doprecyzowania) i wpisu w raporcie zmian
na początku pliku.

**Version**: 1.1.0 | **Ratified**: 2026-11-29 | **Last Amended**: 2026-11-29
