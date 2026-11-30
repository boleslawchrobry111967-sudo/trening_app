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

### Session 2026-11-29 (funkcje według Bolesława)

- Q: Jak ma działać planowanie treningów? → A: Użytkownik wybiera plan treningowy (np. Push Pull, 5x5, 5/3/1). Plan składa się z treningów (A, B, C…) wybieranych z biblioteki treningów i z cyklu treningów i dni przerwy o dowolnej długości; po wyborze planu i daty startu treningi są wpisane w kalendarz.
- Q: Co się dzieje, gdy użytkownik opuści trening? → A: Cały harmonogram przesuwa się o dzień; kolejność treningów i przerwy między nimi zostają zachowane. Trening można też ręcznie przenieść na inny dzień.
- Q: Jak opisać zmianę ciężaru między sesjami? → A: Reguła lub gotowy schemat (tabela, progresja liniowa, procent maksa treningowego) rozpisuje konkretne sesje, a każdą zaplanowaną wartość można ręcznie poprawić, bo ogólna reguła nie każdemu planowi wystarczy.
- Q: Co po zakończeniu rozpiski planu? → A: Zależy od planu: długość i zachowanie po końcu (zakończ, powtórz, powtórz z przyrostem) opisuje szablon planu. Szablony mają ogólny format, np. konfiguracja wczytywana z JSON.
- Q: Co, jeśli użytkownik zrobi mniej, niż zaplanowano? → A: Przy odhaczaniu wpisuje faktyczne wykonanie; kolejne sesje planu pozostają bez zmian.
- Q: Czy serie jednego ćwiczenia są jednakowe? → A: Nie, każda seria może mieć inne powtórzenia, ciężar i RIR (rozgrzewka, piramida).
- Q: Jaką miarą intensywności posługujemy się przy seriach? → A: RIR (powtórzenia w zapasie), zamiast RPE.
- Q: Czy aplikacja ma w przyszłości działać jako REST API i dać się uruchamiać na PC? → A: Tak: logika ma być napisana tak, by później wystawić ją jako REST API używalne w wielu miejscach, oraz testowana i uruchamiana na PC.

### Session 2026-11-29 (test na telefonie)

- Q: Jak pokazywać najbliższe treningi na ekranie modułu? → A: Lista pod przyciskiem „Kalendarz” jest domyślnie zwinięta; rozwija się po dotknięciu.
- Q: Skąd plan bierze ciężary na start? → A: Po wyborze planu użytkownik przechodzi wprowadzenie: podaje maksy treningowe głównych bojów planu, od których liczona jest progresja.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Zapis treningu na siłowni (Priority: P1)

Użytkownik przychodzi na siłownię i rozpoczyna dzisiejszy trening z kalendarza (lub trening
od zera). Widzi listę ćwiczeń z zaplanowanymi seriami (powtórzenia, ciężar, RIR), odhacza
kolejne serie i ćwiczenia, a gdy zrobi mniej lub więcej, wpisuje faktyczne wykonanie.
Na końcu odhacza cały trening. Aplikacja odlicza przerwę między seriami i pokazuje podsumowanie.

**Why this priority**: to podstawowa wartość aplikacji; bez tego nic innego nie ma sensu.

**Independent Test**: przy wyłączonym internecie rozpocząć trening od zera, zapisać kilka
serii dwóch ćwiczeń, zakończyć i zobaczyć podsumowanie oraz trening w historii.

**Acceptance Scenarios**:

1. **Given** brak internetu, **When** użytkownik rozpoczyna trening i zapisuje serię, **Then** seria jest zapisana na telefonie od razu.
2. **Given** trening z planu ma zaplanowaną serię 6 × 100 kg, RIR 2, **When** użytkownik ją odhacza, **Then** seria zapisuje się z zaplanowanymi wartościami jednym dotknięciem.
3. **Given** zaplanowano 6 powtórzeń, **When** użytkownik zrobił 4 i to wpisuje, **Then** zapisuje się faktyczne wykonanie, a kolejne sesje planu się nie zmieniają.
4. **Given** trening od zera i ćwiczenie wykonywane wcześniej, **When** użytkownik je dodaje, **Then** pola serii są wypełnione wartościami z poprzedniego razu.
5. **Given** zapisano serię, **When** startuje minutnik przerwy i ekran zostaje zgaszony, **Then** po upływie czasu użytkownik dostaje powiadomienie.
6. **Given** odhaczono ćwiczenia, **When** użytkownik odhacza cały trening, **Then** trening jest oznaczony w kalendarzu jako wykonany i widać podsumowanie: czas, objętość, liczbę serii i nowe rekordy.

---

### User Story 2 - Plan treningowy w kalendarzu (Priority: P1)

Użytkownik tworzy bibliotekę treningów (np. A Push, B Pull). Każdy trening ma listę ćwiczeń,
a każde ćwiczenie rozpiskę serii (powtórzenia, ciężar lub % maksa treningowego, RIR) oraz
progresję na kolejne sesje. Z treningów buduje plan: cykl treningów i dni przerwy
(np. A, przerwa, B, przerwa, przerwa), czas trwania i zachowanie po końcu. Plan można też
wczytać z gotowego szablonu (plik JSON). Po wybraniu planu i daty startu treningi są
w kalendarzu, z konkretnymi ciężarami na każdą sesję. Gdy użytkownik opuści trening, cały
harmonogram przesuwa się o dzień; pojedynczy trening może też ręcznie przenieść.

**Why this priority**: według Bolesława to funkcja niezbędna; razem z US1 tworzy MVP.

**Independent Test**: utworzyć plan Push Pull (A, przerwa, B, przerwa, przerwa) z progresją
wyciskania A1 6×100, A2 4×105, A3 2×110, wybrać go od dziś i sprawdzić kalendarz, ciężary
w kolejnych sesjach A oraz przesunięcie po opuszczeniu dnia.

**Acceptance Scenarios**:

1. **Given** plan z cyklem A, przerwa, B, przerwa, przerwa i startem w poniedziałek, **When** użytkownik otwiera kalendarz, **Then** A jest w poniedziałek, B w środę, A w sobotę i tak dalej.
2. **Given** ćwiczenie ma progresję tabelaryczną A1 6×100, A2 4×105, A3 2×110, **When** użytkownik otwiera trzeci trening A, **Then** zaplanowane jest 2 × 110 kg.
3. **Given** progresja liniowa +2,5 kg albo procentowa od maksa treningowego, **When** plan jest rozpisany, **Then** każda sesja ma wyliczone ciężary, a użytkownik może ręcznie zmienić dowolną wartość i zmiana zostaje zapamiętana.
4. **Given** trening zaplanowany na dziś nie został wykonany, **When** mija dzień, **Then** ten trening i wszystkie kolejne przesuwają się o dzień, z zachowaniem przerw.
5. **Given** trening w kalendarzu, **When** użytkownik przenosi go na inny dzień, **Then** trening jest w nowym dniu, a kolejne treningi zachowują odstępy względem niego.
6. **Given** plik JSON szablonu planu (np. 5x5, 5/3/1), **When** użytkownik go wczytuje, **Then** plan z treningami i progresją jest dostępny do wyboru; błędny plik daje czytelny komunikat.
7. **Given** plan dobiegł końca, **When** szablon mówi „powtórz z przyrostem”, **Then** rozpiska zaczyna się od nowa z ciężarami podniesionymi o zadaną wartość.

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
i sprawdzić, że historia, treningi, plany z kalendarzem i własne ćwiczenia są kompletne.

**Acceptance Scenarios**:

1. **Given** zapisane dane, **When** użytkownik eksportuje kopię i importuje ją na czystej instalacji, **Then** wszystkie dane są odtworzone bez strat.

---

### Edge Cases

- Aplikacja zostaje zamknięta przez system w trakcie treningu: sesja i zapisane serie muszą przetrwać i dać się kontynuować.
- Użytkownik zmienia jednostki kg ↔ lb: historia jest prezentowana w nowych jednostkach bez utraty dokładności.
- Ćwiczenie z masą własnego ciała z dodatkowym obciążeniem (np. podciąganie z obciążeniem).
- Import pliku kopii z nowszej wersji aplikacji lub uszkodzonego pliku: czytelny komunikat, brak utraty istniejących danych.
- Usunięcie ćwiczenia użytego w historii: historia pozostaje czytelna.
- Użytkownik nie otwiera aplikacji przez kilka dni: przy następnym uruchomieniu harmonogram przesuwa się tak, by najbliższy niewykonany trening wypadał dziś.
- Użytkownik ćwiczy w dzień przerwy: może rozpocząć najbliższy zaplanowany trening wcześniej, a kolejne przesuwają się do przodu z zachowaniem odstępów.
- Zmiana progresji lub maksa treningowego w trakcie planu: przeliczają się tylko przyszłe sesje, bez ręcznie poprawionych wartości i bez wykonanych treningów.
- Ćwiczenie z szablonu JSON nie istnieje w bibliotece: dodawane jest jako ćwiczenie własne.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST działać w pełni offline dla wszystkich funkcji modułu Trening.
- **FR-002**: System MUST przechowywać lokalny profil: imię, jednostki (kg/lb), opcjonalnie masa ciała.
- **FR-003**: System MUST zawierać wbudowaną bibliotekę popularnych ćwiczeń siłowych i pozwalać dodawać własne.
- **FR-004**: Users MUST be able to wyszukiwać i filtrować ćwiczenia po nazwie, partii mięśniowej i sprzęcie.
- **FR-005**: Users MUST be able to tworzyć, kopiować i edytować treningi w bibliotece treningów: lista ćwiczeń, dla każdego ćwiczenia osobne serie (powtórzenia lub czas, ciężar w kg albo % maksa treningowego, RIR, opcjonalnie „ile się da”) i przerwa.
- **FR-006**: Users MUST be able to tworzyć plany treningowe z treningów wybranych z biblioteki: cykl treningów i dni przerwy o dowolnej długości, czas trwania i zachowanie po końcu (zakończ / powtórz / powtórz z przyrostem ciężaru).
- **FR-006a**: System MUST obsługiwać progresję ćwiczenia w trzech typach: tabela sesja po sesji, progresja liniowa (stały przyrost na sesję), progresja procentowa od maksa treningowego; każda wyliczona wartość może być ręcznie poprawiona, a poprawka nie jest nadpisywana przy przeliczeniu.
- **FR-006b**: Users MUST be able to wybrać plan i datę startu; system rozpisuje treningi w kalendarzu z konkretnymi seriami na każdą sesję.
- **FR-006c**: System MUST przesuwać cały harmonogram o dzień, gdy zaplanowany trening nie został wykonany, z zachowaniem kolejności i przerw; Users MUST be able to ręcznie przenieść trening na inny dzień.
- **FR-006d**: System MUST wczytywać i zapisywać szablony planów w formacie JSON (contracts/plan-template-format.md) i zawierać wbudowane szablony przykładowe (Push Pull, 5x5, 5/3/1, 6-4-2-5-3-1 Poliquina).
- **FR-006e**: Po wyborze planu System MUST poprowadzić użytkownika przez wprowadzenie: maksy treningowe głównych bojów planu (podpowiedziane z poprzednich maksów albo z szablonu) i data startu; dopiero potem plan trafia do kalendarza. Zmiana maksa później przelicza tylko przyszłe, niepoprawione ręcznie serie.
- **FR-006f**: Lista najbliższych treningów na ekranie modułu MUST być domyślnie zwinięta pod przyciskiem „Kalendarz” i rozwijana dotknięciem.
- **FR-006g**: Po kroku z maksami (FR-006e) System MUST pokazać drugi krok „Ćwiczenia”: każdy trening planu z listą ćwiczeń i serii (np. „3×5 @80%”). Użytkownik może zamienić ćwiczenie na inne z biblioteki (maks przechodzi na nowe ćwiczenie), usunąć ćwiczenie oraz zmienić serie, powtórzenia, ciężar/% i RIR każdej sesji progresji. Dotyczy każdego planu (wbudowanego i z pliku). Plan ze zmianami zapisuje się jako własna kopia „<nazwa> (moja)”, a oryginał zostaje bez zmian.
- **FR-007**: Users MUST be able to rozpocząć trening z kalendarza lub od zera, odhaczać serie i ćwiczenia, wpisywać faktyczne wykonanie (powtórzenia, ciężar lub czas, RIR, notatka) i odhaczyć cały trening.
- **FR-008**: System MUST wypełniać serie zaplanowanymi wartościami z planu; w treningu od zera podpowiadać wartości z poprzedniego wykonania ćwiczenia.
- **FR-009**: System MUST odliczać przerwę między seriami także przy zgaszonym ekranie i powiadamiać o jej końcu.
- **FR-010**: System MUST pokazywać podsumowanie sesji: czas, objętość, liczba serii, nowe rekordy.
- **FR-011**: System MUST pokazywać historię (lista, kalendarz, szczegóły), wykresy postępu ćwiczenia, rekordy osobiste i regularność.
- **FR-012**: System MUST umożliwiać eksport i import pełnej kopii danych do/z pliku.
- **FR-013**: System MUST nadawać każdemu rekordowi UUID na urządzeniu oraz przechowywać datę modyfikacji i znacznik usunięcia.
- **FR-014**: System MUST mieć ekran główny z kafelkami modułów (na start „Dzisiejszy trening”), gotowy na kolejne moduły.
- **FR-015**: W wersji 1 nie ma żadnego współdzielenia danych między użytkownikami; każdy użytkownik ma tylko własne dane na swoim telefonie. Funkcje dla grupy przyjaciół są poza zakresem MVP (etap 2).
- **FR-016**: Wersja 1 działa bez serwera i bez kont użytkowników. Backend Spring Boot (konta, synchronizacja) powstaje w etapie 2. Dane jednego użytkownika są na jednym telefonie; dostęp z kilku urządzeń i synchronizacja są poza zakresem v1, a przeniesienie danych odbywa się przez kopię zapasową (FR-012).
- **FR-017**: Wersja 1 jest dostarczana przyjaciołom jako podpisany plik APK instalowany ręcznie; aktualizacja nie może kasować danych użytkownika. Przejście na zamknięte testy Google Play nastąpi po ustabilizowaniu aplikacji.
- **FR-018**: Cała logika modułu (plany, progresja, harmonogram, sesje, statystyki, szablony, kopia zapasowa) MUST działać niezależnie od Androida i dać się uruchomić oraz przetestować na PC (constitution.md, zasada VII).
- **FR-019**: Operacje modułu MUST być zaprojektowane jako przypadki użycia, które da się bez zmian logiki wystawić jako REST API ([contracts/rest-api.md](./contracts/rest-api.md)); samo REST API (Spring Boot) powstaje w etapie 2 (decyzja Bolesława z 2026-11-29); w v1 na PC uruchamia się testy logiki i emulator Androida.

### Key Entities *(include if feature involves data)*

- **Użytkownik**: imię, jednostki, ustawienia.
- **Ćwiczenie**: nazwa, partia mięśniowa, sprzęt, typ (ciężar / masa ciała / czas), czy własne.
- **Trening (w bibliotece)**: nazwa (np. „A Push”), opis; uporządkowane ćwiczenia.
- **Ćwiczenie w treningu**: ćwiczenie, kolejność, przerwa, progresja (typ i parametry).
- **Szablon planu**: nazwa, opis, cykl (treningi i dni przerwy), czas trwania, zachowanie po końcu, maksy treningowe.
- **Aktywny plan**: wybrany szablon, data startu, stan cyklu.
- **Zaplanowany trening**: dzień w kalendarzu, trening, numer sesji (A1, A2…), status (zaplanowany / wykonany).
- **Zaplanowana seria**: powtórzenia lub czas, ciężar, RIR, „ile się da”, znacznik ręcznej poprawki.
- **Sesja treningowa**: data, start i koniec, zaplanowany trening (opcjonalnie), notatka.
- **Seria (wykonana)**: sesja, ćwiczenie, numer, faktyczne powtórzenia, ciężar, czas, RIR, notatka, zaplanowana seria (opcjonalnie).
- **Rekord osobisty**: wyliczany z serii.

Każda encja ma UUID, datę modyfikacji i znacznik usunięcia (zasada V konstytucji).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Zapis jednej serii z podpowiedzianymi wartościami zajmuje najwyżej 2 dotknięcia.
- **SC-002**: Aplikacja uruchamia się w mniej niż 2 s na telefonie z Androidem 8.0+.
- **SC-003**: 100% funkcji modułu Trening działa w trybie samolotowym.
- **SC-004**: Eksport i import kopii odtwarza 100% danych (sesje, serie, treningi, plany, kalendarz, własne ćwiczenia).
- **SC-005**: Minutnik przerwy powiadamia o końcu przerwy z dokładnością do 2 s przy zgaszonym ekranie.
- **SC-006**: Wszystkie testy logiki przechodzą na PC poleceniem `./gradlew :domain:test` bez emulatora i telefonu.

## Assumptions

- Użytkownicy to mała zamknięta grupa (kilka–kilkanaście osób); bez publicznej dystrybucji, każdy korzysta osobno na jednym telefonie.
- Tylko trening siłowy, w tym ćwiczenia z masą ciała i na czas; cardio poza zakresem.
- Android 8.0 (API 26) i nowsze; interfejs po polsku.
- Etap 1 bez serwera, kopia zapasowa przez plik; Spring Boot w etapie 2 (potwierdzone 2026-11-29).
- Aplikacja Android powstaje w Javie (decyzja P3 z 2026-11-29, zob. `plan.md`).
- Wbudowane szablony 5x5 i 5/3/1 są przykładami do edycji; ich szczegóły (dokładne procenty, przyrosty) można zmienić.
- Poza zakresem: iOS, wersja webowa, moduł dieta, płatności, zegarki i opaski.
