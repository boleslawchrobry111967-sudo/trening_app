# Aplikacja do planowania i śledzenia treningu — założenia

**Wersja:** 0.2
**Data:** 2026-11-29
**Status:** do dyskusji

> Oznaczenia w dokumencie:
> - **[USTALONE]** — potwierdzone przez Bolesława.
> - **[ZAŁOŻENIE]** — moja propozycja przyjęta na start, do potwierdzenia lub zmiany.
> - **[PYTANIE Pn]** — otwarta kwestia. Pełna lista na końcu dokumentu.

## Zmiany względem wersji 0.1

- Platforma: tylko Android, działanie offline.
- Dyscyplina: trening siłowy (siłownia). Cardio wypada z MVP.
- Użytkownicy: Bolesław i grono przyjaciół.
- Technologia: Java + Spring. Opisano, jak pogodzić Spring (technologia serwerowa) z aplikacją offline na telefonie (rozdział 6).
- Architektura modułowa: trening to pierwszy moduł, w przyszłości kolejne (np. dieta).

---

## 1. Cel i wizja produktu

Aplikacja na Androida pozwala **zaplanować trening na siłowni**, **zapisać jego wykonanie** i **śledzić postępy**. Działa bez internetu.

**[USTALONE]** Aplikacja jest pomyślana jako **platforma z modułami**. Trening to pierwszy moduł. Kolejne (np. dieta, pomiary ciała, sen) mają dać się dodać bez przebudowy całości.

Główna wartość:
- jedno miejsce na plan i dziennik treningów,
- szybkie notowanie serii na siłowni, także bez zasięgu,
- czytelny podgląd postępów (wykresy, rekordy, regularność).

## 2. Użytkownicy

**[USTALONE]** Bolesław i jego przyjaciele: mała, zamknięta grupa (kilka do kilkunastu osób). Aplikacja nie jest na razie przeznaczona do publicznej dystrybucji.

Konsekwencje:
- każdy ma własne dane treningowe,
- dystrybucja może odbywać się poza Google Play (plik APK) lub przez zamknięte testy w Google Play **[PYTANIE P4]**,
- nie potrzeba skalowania na tysiące użytkowników.

**[PYTANIE P1]** Czy przyjaciele mają cokolwiek współdzielić? Na przykład:
- a) nic, każdy korzysta osobno na swoim telefonie,
- b) udostępnianie szablonów i planów treningowych między sobą,
- c) wgląd we wzajemne wyniki, wspólne rankingi lub rywalizacja.

Odpowiedź decyduje, czy w pierwszej wersji potrzebny jest serwer (rozdział 6).

## 3. Rodzaj treningu

**[USTALONE]** Trening siłowy na siłowni: ćwiczenia, serie, powtórzenia, ciężar.

**[ZAŁOŻENIE]** Obsługujemy też ćwiczenia z masą własnego ciała (np. podciąganie, z opcjonalnym obciążeniem) oraz ćwiczenia na czas (np. deska). Cardio, bieganie itp. poza zakresem.

## 4. Zakres funkcjonalny

### 4.1. MVP — moduł Trening

**Profil (lokalny)**
- imię, jednostki (kg/lb), opcjonalnie masa ciała,
- konto i logowanie tylko, jeśli będzie serwer (P1).

**Biblioteka ćwiczeń**
- gotowa lista popularnych ćwiczeń siłowych (nazwa, partia mięśniowa, sprzęt),
- dodawanie własnych ćwiczeń,
- wyszukiwanie i filtrowanie.

**Planowanie**
- szablony treningów (np. „Trening A — klatka i plecy”): ćwiczenia z planowaną liczbą serii, powtórzeń, ciężarem i przerwą,
- plan tygodniowy / kalendarz: przypisanie treningów do dni,
- kopiowanie i edycja szablonów.

**Rejestrowanie treningu**
- start z szablonu lub „od zera”,
- zapis serii: powtórzenia, ciężar, opcjonalnie RPE i notatka,
- podpowiedź wartości z poprzedniego treningu,
- minutnik przerwy między seriami (działający przy zgaszonym ekranie, z powiadomieniem),
- podsumowanie po treningu (czas, objętość, liczba serii, nowe rekordy).

**Historia i postępy**
- lista i kalendarz treningów,
- szczegóły treningu,
- wykres postępu dla ćwiczenia (maks. ciężar, szacowany 1RM, objętość),
- rekordy osobiste (PR),
- regularność (treningi w tygodniu/miesiącu).

**Dane**
- kopia zapasowa i przywracanie (eksport/import pliku), żeby nie stracić danych przy zmianie telefonu **[ZAŁOŻENIE]** — ważne, jeśli na start nie będzie serwera.

### 4.2. Kolejne wersje

- synchronizacja z serwerem i dostęp z kilku urządzeń,
- funkcje dla grupy przyjaciół (wg P1),
- gotowe plany treningowe, automatyczna progresja ciężaru,
- pomiary ciała,
- przypomnienia o treningu,
- integracja z Health Connect (Android),
- kolejne moduły: **dieta** i inne.

## 5. Wymagania niefunkcjonalne

- **Offline-first [USTALONE]:** wszystkie funkcje modułu Trening działają bez internetu. Dane zapisywane są najpierw na telefonie.
- **Użyteczność:** zapis serii 1–2 dotknięciami, obsługa jedną ręką, duże przyciski, tryb ciemny.
- **Wydajność:** start < 2 s, brak opóźnień podczas treningu.
- **Wspierane wersje Androida:** **[ZAŁOŻENIE]** Android 8.0 (API 26) i nowsze.
- **Prywatność:** dane przede wszystkim na urządzeniu. Jeśli powstanie serwer: HTTPS, bezpieczne hasła, możliwość usunięcia konta z danymi.
- **Język:** **[ZAŁOŻENIE]** polski.
- **Modułowość:** nowe moduły (np. dieta) dodawane bez zmian w istniejącym module Trening (rozdział 6.3).

## 6. Założenia techniczne

### 6.1. Spring a aplikacja offline na Androidzie — na co uważać

**Spring (Spring Boot) to technologia serwerowa.** Nie działa na telefonie z Androidem. Służy do budowy backendu: API, bazy danych na serwerze, logowania użytkowników. Aplikacja offline na telefonie musi być napisana w technologii androidowej.

Dobra wiadomość: Android natywnie wspiera **Javę** (oraz Kotlin, bardzo do Javy zbliżony). Dzięki temu cały projekt może pozostać w ekosystemie JVM.

**Proponowany podział:**

| Część | Technologia | Rola |
|---|---|---|
| Aplikacja na Androida | Java (lub Kotlin) + Android SDK, baza **Room (SQLite)** | Cała logika treningu, działanie offline, dane na telefonie |
| Backend (opcjonalny) | **Java + Spring Boot**, PostgreSQL | Konta, kopia danych w chmurze, synchronizacja, funkcje grupowe dla przyjaciół |
| Wspólny kod | Moduł Java z modelami danych (DTO) | Te same struktury danych w aplikacji i na serwerze |

**Rekomendowana kolejność:**
1. **Etap 1:** aplikacja na Androida działająca w pełni offline, bez serwera. Kopia zapasowa przez eksport pliku.
2. **Etap 2:** backend w Spring Boot do synchronizacji i funkcji dla grupy przyjaciół. Aplikacja wysyła zmiany w tle, gdy jest internet.

Dzięki temu szybciej powstaje działająca aplikacja, a Spring wchodzi wtedy, gdy rzeczywiście jest potrzebny (wspólne dane, kilka urządzeń).

**[PYTANIE P2]** Czy Spring ma być już w pierwszej wersji (np. bo chcesz się go uczyć lub masz w nim doświadczenie), czy może poczekać do etapu 2?

**[PYTANIE P3]** Aplikacja na Androida w **Javie** czy w **Kotlinie**? Kotlin jest obecnie rekomendowany przez Google i nowoczesne biblioteki (Jetpack Compose) są pisane z myślą o nim. Java jest w pełni wspierana, ale interfejs będzie oparty na starszym podejściu (widoki XML).

### 6.2. Stos technologiczny (propozycja)

**Aplikacja Android**
- język: Java lub Kotlin (P3),
- interfejs: Jetpack Compose (Kotlin) lub widoki XML (Java),
- architektura: MVVM (ViewModel + LiveData/Flow), repozytoria,
- baza lokalna: Room (SQLite),
- zadania w tle (synchronizacja, przypomnienia): WorkManager,
- wstrzykiwanie zależności: Hilt,
- wykresy: MPAndroidChart lub podobna biblioteka,
- budowanie: Gradle, wieloprojektowy (moduły).

**Backend (etap 2)**
- Java 21 + Spring Boot 3: Spring Web (REST API), Spring Data JPA, Spring Security (JWT),
- baza: PostgreSQL, migracje Flyway,
- uruchamianie: Docker, tani serwer VPS lub darmowy plan w chmurze,
- dokumentacja API: OpenAPI (Swagger).

**Wspólne**
- repozytorium Git (GitHub), automatyczne budowanie i testy (GitHub Actions),
- testy: JUnit 5, testy bazy Room, testy integracyjne Spring.

### 6.3. Architektura modułowa

Cel: moduł Trening jako pierwszy z wielu (dieta itd.).

- **Rdzeń aplikacji (core):** nawigacja, profil użytkownika, ustawienia, wspólna baza danych, mechanizm kopii zapasowej i synchronizacji, wspólne komponenty interfejsu.
- **Moduły funkcjonalne:** osobne moduły Gradle, np. `feature-training`, w przyszłości `feature-diet`. Każdy ma własne ekrany, tabele w bazie i logikę.
- **Ekran główny:** pulpit z kafelkami modułów (np. „Dzisiejszy trening”, w przyszłości „Dzisiejsze posiłki”).
- **Zasada:** moduły nie zależą od siebie nawzajem, tylko od rdzenia. Wymiana informacji (np. dieta korzysta z wydatku energetycznego z treningu) przez interfejsy w rdzeniu.
- Backend analogicznie: pakiety lub moduły per obszar (`training`, `diet`) w jednej aplikacji Spring Boot (modułowy monolit).

### 6.4. Wstępny model danych (moduł Trening)

- **Użytkownik** — id, imię, jednostki, ustawienia.
- **Ćwiczenie** — id, nazwa, partia mięśniowa, sprzęt, typ (ciężar / masa ciała / czas), czy własne.
- **Szablon treningu** — id, nazwa, opis.
- **Pozycja szablonu** — ćwiczenie, kolejność, planowane serie / powtórzenia / ciężar / przerwa.
- **Plan** — id, nazwa, przypisanie szablonów do dni tygodnia.
- **Sesja treningowa** — id, data, start i koniec, szablon źródłowy, notatka.
- **Seria** — sesja, ćwiczenie, numer, powtórzenia, ciężar, czas, RPE, notatka.
- **Rekord osobisty** — wyliczany z serii.

Pod przyszłą synchronizację każdy rekord ma: identyfikator UUID (nadawany na telefonie), datę modyfikacji i znacznik usunięcia.

## 7. Poza zakresem (na teraz)

- cardio i inne dyscypliny,
- iOS i wersja w przeglądarce,
- moduł dieta (zaplanowany na później, architektura go uwzględnia),
- płatności, publikacja publiczna,
- zegarki i opaski.

## 8. Otwarte pytania

| # | Pytanie | Moje założenie | Na co wpływa |
|---|---|---|---|
| P1 | Czy przyjaciele mają coś współdzielić (nic / plany / wyniki i rankingi)? | Na start nic, każdy osobno | Czy serwer jest potrzebny w etapie 1 |
| P2 | Spring już w pierwszej wersji, czy w etapie 2? | Etap 2 | Kolejność prac, czas do pierwszej wersji |
| P3 | Aplikacja Android w Javie czy w Kotlinie? | Do decyzji (Kotlin rekomendowany przez Google) | Biblioteki, sposób budowy interfejsu |
| P4 | Jak przekazać aplikację przyjaciołom: plik APK czy zamknięte testy w Google Play? | Plik APK na start | Konto deweloperskie Google, aktualizacje |
| P5 | Jakie masz doświadczenie: Java/Spring tak, a Android? | — | Poziom szczegółowości kolejnych kroków |
| P6 | Czy potrzebny jest dostęp z kilku urządzeń lub kopia w chmurze od początku? | Nie, eksport pliku wystarczy | Serwer w etapie 1 |
| P7 | Jaki horyzont czasowy na pierwszą wersję? | — | Wielkość MVP |
| P8 | Czy są aplikacje treningowe, które lubisz lub których brakami jesteś zmęczony? | — | Priorytety funkcji, UX |

## 9. Następne kroki

1. Odpowiedzi na P1–P3.
2. Opis scenariuszy użytkownika (user stories) i listy ekranów modułu Trening.
3. Ostateczny wybór stosu technologicznego i struktury modułów.
4. Wersja 0.3 dokumentu.
