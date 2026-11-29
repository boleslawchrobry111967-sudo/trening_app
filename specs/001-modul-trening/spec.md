# Feature Specification: Moduł Trening (MVP)

**Feature Branch**: `001-modul-trening`

**Created**: 2026-11-29

**Status**: Draft

**Input**: Założenia v0.2 (`docs/zalozenia-aplikacji-treningowej.md`): aplikacja na Androida
do planowania i śledzenia treningu siłowego, działająca offline, dla Bolesława i grona
przyjaciół; trening to pierwszy moduł platformy modułowej.

## Clarifications

### Session 2026-11-29

- Q: Co przyjaciele mają współdzielić w pierwszej wersji aplikacji? → A: Nic, każdy korzysta osobno na swoim telefonie; współdzielenie przechodzi do etapu 2.
- Q: Czy serwer w Spring Boot ma powstać już w pierwszej wersji? → A: Nie, dopiero w etapie 2; wersja 1 to sama aplikacja offline bez kont i serwera.
- Q: Czy w pierwszej wersji potrzebujesz tych samych danych na kilku urządzeniach? → A: Nie, dane są na jednym telefonie; przeniesienie na nowy telefon przez plik kopii zapasowej.
- Q: Jak przekazać aplikację przyjaciołom w pierwszej wersji? → A: Na start plik APK, przejście na zamknięte testy Google Play, gdy aplikacja się ustabilizuje.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Zapis treningu na siłowni (Priority: P1)

Użytkownik przychodzi na siłownię, rozpoczyna trening (z szablonu lub od zera), dodaje
ćwiczenia i notuje kolejne serie: powtórzenia i ciężar, opcjonalnie RPE i notatkę.
Aplikacja podpowiada wartości z poprzedniego treningu i odlicza przerwę między seriami.
Po zakończeniu widzi podsumowanie.

**Why this priority**: to podstawowa wartość aplikacji; bez tego nic innego nie ma sensu.

**Independent Test**: przy wyłączonym internecie rozpocząć trening od zera, zapisać kilka
serii dwóch ćwiczeń, zakończyć i zobaczyć podsumowanie oraz trening w historii.

**Acceptance Scenarios**:

1. **Given** brak internetu, **When** użytkownik rozpoczyna trening i zapisuje serię, **Then** seria jest zapisana na telefonie od razu.
2. **Given** użytkownik wykonywał już dane ćwiczenie, **When** dodaje je do nowego treningu, **Then** pola serii są wstępnie wypełnione wartościami z poprzedniego razu, a zapis wymaga 1–2 dotknięć.
3. **Given** zapisano serię, **When** startuje minutnik przerwy i ekran zostaje zgaszony, **Then** po upływie czasu użytkownik dostaje powiadomienie.
4. **Given** trening się zakończył, **When** użytkownik kończy sesję, **Then** widzi czas, objętość, liczbę serii i nowe rekordy.

---

### User Story 2 - Szablony i plan tygodniowy (Priority: P2)

Użytkownik tworzy szablony treningów (np. „Trening A — klatka i plecy”) z ćwiczeniami
i planowaną liczbą serii, powtórzeń, ciężarem i przerwą, a następnie przypisuje je do dni
tygodnia. Może szablony kopiować i edytować.

**Why this priority**: przyspiesza rozpoczęcie treningu i porządkuje plan, ale zapis
treningu działa bez tego.

**Independent Test**: utworzyć szablon, przypisać go do poniedziałku, w poniedziałek
rozpocząć trening z tego szablonu i sprawdzić, że ćwiczenia i planowane wartości się pojawiły.

**Acceptance Scenarios**:

1. **Given** istnieje szablon, **When** użytkownik rozpoczyna trening z szablonu, **Then** sesja zawiera ćwiczenia z szablonu w ustalonej kolejności.
2. **Given** szablon przypisany do dnia tygodnia, **When** nadchodzi ten dzień, **Then** ekran główny pokazuje go jako „Dzisiejszy trening”.
3. **Given** istnieje szablon, **When** użytkownik go kopiuje i zmienia kopię, **Then** oryginał pozostaje bez zmian.

---

### User Story 3 - Historia i postępy (Priority: P3)

Użytkownik przegląda listę i kalendarz treningów, szczegóły każdej sesji, wykres postępu
dla ćwiczenia (maks. ciężar, szacowany 1RM, objętość), rekordy osobiste i regularność.

**Why this priority**: motywuje i pokazuje efekty, ale wymaga wcześniej zebranych danych.

**Independent Test**: mając kilka zapisanych sesji, otworzyć wykres dla jednego ćwiczenia
i listę rekordów; wartości zgadzają się z zapisanymi seriami.

**Acceptance Scenarios**:

1. **Given** kilka sesji z danym ćwiczeniem, **When** użytkownik otwiera jego wykres, **Then** widzi przebieg maks. ciężaru, szacowanego 1RM i objętości w czasie.
2. **Given** nowa seria przekracza dotychczasowy rekord, **When** zostaje zapisana, **Then** rekord osobisty jest zaktualizowany i oznaczony w podsumowaniu.

---

### User Story 4 - Biblioteka ćwiczeń (Priority: P2)

Użytkownik korzysta z gotowej listy popularnych ćwiczeń siłowych (nazwa, partia
mięśniowa, sprzęt, typ: ciężar / masa ciała / czas), wyszukuje i filtruje je oraz dodaje
własne.

**Why this priority**: potrzebna do sprawnego zapisu treningu; minimalna lista wystarczy na start.

**Independent Test**: wyszukać „przysiad”, przefiltrować po partii „nogi”, dodać własne
ćwiczenie i użyć go w treningu.

**Acceptance Scenarios**:

1. **Given** biblioteka ćwiczeń, **When** użytkownik wpisuje fragment nazwy, **Then** lista zawęża się do pasujących ćwiczeń.
2. **Given** ćwiczenie typu „czas” (np. deska), **When** użytkownik zapisuje serię, **Then** zapisuje czas zamiast powtórzeń i ciężaru.

---

### User Story 5 - Kopia zapasowa (Priority: P2)

Użytkownik eksportuje wszystkie swoje dane do pliku i przywraca je na nowym telefonie.

**Why this priority**: bez serwera (etap 1) to jedyna ochrona przed utratą danych.

**Independent Test**: wyeksportować dane, zainstalować aplikację od nowa, zaimportować plik
i sprawdzić, że historia, szablony i własne ćwiczenia są kompletne.

**Acceptance Scenarios**:

1. **Given** zapisane dane, **When** użytkownik eksportuje kopię i importuje ją na czystej instalacji, **Then** wszystkie dane są odtworzone bez strat.

---

### Edge Cases

- Aplikacja zostaje zamknięta przez system w trakcie treningu: sesja i zapisane serie muszą przetrwać i dać się kontynuować.
- Użytkownik zmienia jednostki kg ↔ lb: historia jest prezentowana w nowych jednostkach bez utraty dokładności.
- Ćwiczenie z masą własnego ciała z dodatkowym obciążeniem (np. podciąganie z obciążeniem).
- Import pliku kopii z nowszej wersji aplikacji lub uszkodzonego pliku: czytelny komunikat, brak utraty istniejących danych.
- Usunięcie ćwiczenia użytego w historii: historia pozostaje czytelna.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST działać w pełni offline dla wszystkich funkcji modułu Trening.
- **FR-002**: System MUST przechowywać lokalny profil: imię, jednostki (kg/lb), opcjonalnie masa ciała.
- **FR-003**: System MUST zawierać wbudowaną bibliotekę popularnych ćwiczeń siłowych i pozwalać dodawać własne.
- **FR-004**: Users MUST be able to wyszukiwać i filtrować ćwiczenia po nazwie, partii mięśniowej i sprzęcie.
- **FR-005**: Users MUST be able to tworzyć, kopiować i edytować szablony treningów z planowanymi seriami, powtórzeniami, ciężarem i przerwą.
- **FR-006**: Users MUST be able to przypisywać szablony do dni tygodnia (plan tygodniowy).
- **FR-007**: Users MUST be able to rozpocząć trening z szablonu lub od zera i zapisywać serie (powtórzenia, ciężar lub czas, opcjonalnie RPE i notatka).
- **FR-008**: System MUST podpowiadać wartości serii z poprzedniego wykonania ćwiczenia.
- **FR-009**: System MUST odliczać przerwę między seriami także przy zgaszonym ekranie i powiadamiać o jej końcu.
- **FR-010**: System MUST pokazywać podsumowanie sesji: czas, objętość, liczba serii, nowe rekordy.
- **FR-011**: System MUST pokazywać historię (lista, kalendarz, szczegóły), wykresy postępu ćwiczenia, rekordy osobiste i regularność.
- **FR-012**: System MUST umożliwiać eksport i import pełnej kopii danych do/z pliku.
- **FR-013**: System MUST nadawać każdemu rekordowi UUID na urządzeniu oraz przechowywać datę modyfikacji i znacznik usunięcia.
- **FR-014**: System MUST mieć ekran główny z kafelkami modułów (na start „Dzisiejszy trening”), gotowy na kolejne moduły.
- **FR-015**: W wersji 1 nie ma żadnego współdzielenia danych między użytkownikami; każdy użytkownik ma tylko własne dane na swoim telefonie. Funkcje dla grupy przyjaciół są poza zakresem MVP (etap 2).
- **FR-016**: Wersja 1 działa bez serwera i bez kont użytkowników. Backend Spring Boot (konta, synchronizacja) powstaje w etapie 2. Dane jednego użytkownika są na jednym telefonie; dostęp z kilku urządzeń i synchronizacja są poza zakresem v1, a przeniesienie danych odbywa się przez kopię zapasową (FR-012).
- **FR-017**: Wersja 1 jest dostarczana przyjaciołom jako podpisany plik APK instalowany ręcznie; aktualizacja nie może kasować danych użytkownika. Przejście na zamknięte testy Google Play nastąpi po ustabilizowaniu aplikacji.

### Key Entities *(include if feature involves data)*

- **Użytkownik**: imię, jednostki, ustawienia.
- **Ćwiczenie**: nazwa, partia mięśniowa, sprzęt, typ (ciężar / masa ciała / czas), czy własne.
- **Szablon treningu**: nazwa, opis; zawiera uporządkowane pozycje.
- **Pozycja szablonu**: ćwiczenie, kolejność, planowane serie / powtórzenia / ciężar / przerwa.
- **Plan**: nazwa, przypisanie szablonów do dni tygodnia.
- **Sesja treningowa**: data, start i koniec, szablon źródłowy (opcjonalnie), notatka.
- **Seria**: sesja, ćwiczenie, numer, powtórzenia, ciężar, czas, RPE, notatka.
- **Rekord osobisty**: wyliczany z serii.

Każda encja ma UUID, datę modyfikacji i znacznik usunięcia (zasada V konstytucji).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Zapis jednej serii z podpowiedzianymi wartościami zajmuje najwyżej 2 dotknięcia.
- **SC-002**: Aplikacja uruchamia się w mniej niż 2 s na telefonie z Androidem 8.0+.
- **SC-003**: 100% funkcji modułu Trening działa w trybie samolotowym.
- **SC-004**: Eksport i import kopii odtwarza 100% danych (sesje, serie, szablony, własne ćwiczenia).
- **SC-005**: Minutnik przerwy powiadamia o końcu przerwy z dokładnością do 2 s przy zgaszonym ekranie.

## Assumptions

- Użytkownicy to mała zamknięta grupa (kilka–kilkanaście osób); bez publicznej dystrybucji, każdy korzysta osobno na jednym telefonie.
- Tylko trening siłowy, w tym ćwiczenia z masą ciała i na czas; cardio poza zakresem.
- Android 8.0 (API 26) i nowsze; interfejs po polsku.
- Etap 1 bez serwera, kopia zapasowa przez plik; Spring Boot w etapie 2 (potwierdzone 2026-11-29).
- Język aplikacji Android (Java czy Kotlin) zostanie wybrany w `/speckit-plan` (otwarte pytanie P3).
- Poza zakresem: iOS, wersja webowa, moduł dieta, płatności, zegarki i opaski.
