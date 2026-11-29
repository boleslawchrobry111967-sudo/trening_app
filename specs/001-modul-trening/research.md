# Research: Moduł Trening (MVP)

Decyzje techniczne dla planu. Każda: decyzja, uzasadnienie, rozważane alternatywy.

## 1. Język aplikacji Android (P3)

- **Decyzja:** Java 17.
- **Uzasadnienie:** wybór Bolesława (2026-11-29); znany język, ten sam co backend w etapie 2,
  model danych można później przenieść do wspólnego modułu z serwerem.
- **Alternatywy:** Kotlin + Jetpack Compose (rekomendowany przez Google, odrzucony, bo
  oznacza naukę nowego języka); React Native (opłaca się przy iOS/web, poza zakresem).

## 2. Interfejs użytkownika

- **Decyzja:** widoki XML + Material Components 3, fragmenty, Navigation Component,
  ViewBinding, motyw ciemny jako domyślny.
- **Uzasadnienie:** Jetpack Compose jest praktycznie tylko dla Kotlina; widoki XML są w pełni
  wspierane w Javie i mają dużo przykładów.
- **Alternatywy:** Compose (wymaga Kotlina).

## 3. Architektura

- **Decyzja:** MVVM: Fragment → ViewModel (LiveData) → Repozytorium → DAO Room.
  Obliczenia (1RM, objętość, rekordy) w czystych klasach Javy w `domain/`, bez zależności
  od Androida, testowane JUnit 5.
- **Uzasadnienie:** standard zalecany przez Google, łatwe testy logiki.
- **Alternatywy:** MVI, Clean Architecture z warstwą use-case'ów (zbyt ciężkie na MVP, zasada VI).

## 4. Baza danych

- **Decyzja:** Room; klucze główne jako `String` UUID nadawane w aplikacji; pola
  `updatedAt` (epoch ms) i `deleted` (soft delete) w każdej encji; migracje Room od wersji 1.
- **Uzasadnienie:** zasady I i V konstytucji.
- **Alternatywy:** czysty SQLite (więcej kodu), Realm (dodatkowa zależność, słabsza integracja z AndroidX).

## 5. Wstrzykiwanie zależności

- **Decyzja:** Hilt.
- **Uzasadnienie:** oficjalne wsparcie dla Javy i AndroidX, łatwe łączenie modułów Gradle.
- **Alternatywy:** ręczna konfiguracja (szybko rośnie przy wielu modułach), Koin (dla Kotlina).

## 6. Minutnik przerwy przy zgaszonym ekranie

- **Decyzja:** foreground service typu `shortService`/`specialUse` z trwałym powiadomieniem
  pokazującym odliczanie, plus `AlarmManager.setExactAndAllowWhileIdle` jako zabezpieczenie
  sygnału końca przerwy; uprawnienie `POST_NOTIFICATIONS` (Android 13+).
- **Uzasadnienie:** zwykły timer w Activity zatrzymuje się po wygaszeniu ekranu; WorkManager
  nie gwarantuje dokładności co do sekund (SC-005).
- **Alternatywy:** tylko AlarmManager (brak odliczania w powiadomieniu), WorkManager (niedokładny).
- **Do sprawdzenia w implementacji:** dokładny typ foreground service wymagany dla aktualnego targetSdk.
- **Zmiana w implementacji (2026-11-29):** bez foreground service. Odliczanie w powiadomieniu robi
  system (`setUsesChronometer` + `setChronometerCountDown`, Android 7+), a koniec przerwy wyzwala
  `AlarmManager.setExactAndAllowWhileIdle` (uprawnienie `SCHEDULE_EXACT_ALARM`; bez niego alarm
  niedokładny). Prościej i bez typu usługi wymaganego przez Androida 14.

## 7. Wykresy

- **Decyzja:** MPAndroidChart.
- **Uzasadnienie:** dojrzała, darmowa biblioteka z API w Javie, wykresy liniowe wystarczą.
- **Alternatywy:** własne rysowanie na Canvas (więcej pracy).

## 8. Kopia zapasowa

- **Decyzja:** jeden plik JSON z numerem wersji formatu, zapis/odczyt przez Storage Access
  Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`), serializacja Gson.
  Import w jednej transakcji: najpierw walidacja całego pliku, dopiero potem zapis.
- **Uzasadnienie:** FR-012, przypadki brzegowe (uszkodzony plik, nowsza wersja) bez utraty danych.
- **Alternatywy:** kopia bazy SQLite (zależna od wersji schematu), Android Auto Backup
  (brak kontroli, wymaga konta Google). Szczegóły: [contracts/backup-format.md](./contracts/backup-format.md).

## 9. Szacowany 1RM

- **Decyzja:** intensywność serii zapisywana jako RIR (0–5), zgodnie z planami Bolesława; RPE nie jest używane.
- **Decyzja:** wzór Epleya `1RM = ciężar × (1 + powtórzenia / 30)`, liczony dla serii 1–12 powtórzeń;
  dla 1 powtórzenia 1RM = ciężar.
- **Uzasadnienie:** najpopularniejszy wzór w aplikacjach treningowych, prosty do testowania.
- **Alternatywy:** Brzycki (mniej dokładny przy wyższych powtórzeniach).

## 10. Jednostki

- **Decyzja:** ciężar zapisywany zawsze w kilogramach (`double`), przeliczany do lb tylko przy
  wyświetlaniu i wprowadzaniu.
- **Uzasadnienie:** zmiana jednostek bez utraty dokładności historii (przypadek brzegowy w spec).

## 11. Budowanie i CI

- **Decyzja:** Gradle z version catalog (`libs.versions.toml`), GitHub Actions: build + testy
  jednostkowe przy każdym PR; podpisany APK budowany ręcznie lub z taga (FR-017).
- **Uzasadnienie:** proces pracy z konstytucji.

## 12. Biblioteka ćwiczeń

- **Decyzja:** ok. 60 popularnych ćwiczeń siłowych z polskimi nazwami w pliku JSON w zasobach
  modułu; wczytywane do bazy przy pierwszym uruchomieniu (`RoomDatabase.Callback`), z stałymi UUID.
- **Uzasadnienie:** stałe UUID pozwalają na import kopii i przyszłą synchronizację bez duplikatów.

## 13. Silnik progresji

- **Decyzja:** czysta klasa Javy `ProgressionEngine` w `domain/`, która z opisu progresji
  (`TABLE` / `LINEAR` / `PERCENT`, [plan-template-format.md](./contracts/plan-template-format.md))
  i numeru sesji wylicza listę zaplanowanych serii. Wynik jest materializowany w tabeli
  `PlannedSet`, a ręczne poprawki oznaczane `manuallyEdited` i pomijane przy przeliczeniu.
- **Uzasadnienie:** Bolesław: ogólna reguła nie każdemu planowi wystarczy, więc wynik musi być
  edytowalny; trzy typy pokrywają Push Pull, 5x5 i 5/3/1, a tabela jest wyjściem awaryjnym
  dla każdego innego planu.
- **Alternatywy:** własny język formuł / skrypty w szablonie (zbyt złożone na MVP, trudne
  do walidacji); tylko tabela (za dużo ręcznego wpisywania przy 5x5).

## 14. Harmonogram i przesuwanie

- **Decyzja:** `ScheduleEngine` generuje `ScheduledWorkout` z cyklu planu (z dniem przerwy
  zapisanym jako `gapBeforeDays`) z wyprzedzeniem 8 tygodni lub do końca planu. Przy starcie
  aplikacji i o północy (WorkManager, zadanie dzienne) sprawdza zaległe `PLANNED` i przesuwa
  całą resztę harmonogramu (decyzja 1a). Ręczne przeniesienie używa tej samej funkcji.
- **Uzasadnienie:** zapisane daty pozwalają szybko wyświetlić kalendarz; przesunięcie to jedno
  przeliczenie dat bez zmiany kolejności i numerów sesji (A1, A2…), więc progresja się nie psuje.
- **Alternatywy:** liczenie dat w locie z cyklu i listy opuszczonych dni (trudniejsze ręczne
  przenoszenie i trudniejsza kopia zapasowa).

## 15. Format szablonów planów

- **Decyzja:** JSON wg [plan-template-format.md](./contracts/plan-template-format.md), wczytywany
  przez Storage Access Framework i z zasobów (szablony wbudowane), serializacja Gson.
- **Uzasadnienie:** prośba Bolesława o konfigurację zaciąganą z JSON; ten sam format do
  udostępniania planów przyjaciołom plikiem w przyszłości.

## 16. Rdzeń w czystej Javie i przyszłe REST API

- **Decyzja:** architektura portów i adapterów. Moduł `domain` (czysta Java 17) zawiera model,
  silniki (progresja, harmonogram, statystyki), parser szablonów, logikę kopii zapasowej
  i przypadki użycia (`usecase/`), a dostęp do danych przez interfejsy w `port/`.
  Android implementuje porty na Room, a serwer Spring Boot (etap 2) na JPA. Przypadki użycia
  przyjmują i zwracają proste obiekty (rekordy Javy), które REST wystawia jako JSON
  ([contracts/rest-api.md](./contracts/rest-api.md)).
- **Uzasadnienie:** prośba Bolesława o REST API „do wykorzystania w wielu miejscach” i o
  testy na PC; logika pisana raz działa na telefonie i na serwerze; testy bez emulatora są
  szybkie.
- **Koszt:** osobne klasy domenowe i encje Room oraz mapowanie między nimi; trochę więcej kodu
  na starcie.
- **Alternatywy:** logika w ViewModelach / DAO Androida (szybciej na start, ale nie do użycia
  na serwerze ani na PC); Kotlin Multiplatform (odrzucony razem z Kotlinem).
- **Do pilnowania:** `domain` nie może używać `java.time` ponad to, co daje desugaring na API 26,
  ani bibliotek z refleksją niedziałającą na Androidzie; JSON w `domain` przez Gson.

## 17. Uruchamianie i testowanie na PC

- **Decyzja:** `./gradlew :domain:test` uruchamia całą logikę na PC (JDK 17), z repozytoriami
  w pamięci; aplikacja Android uruchamiana na emulatorze w Android Studio. Serwer REST na PC
  powstaje dopiero w etapie 2 (decyzja Bolesława z 2026-11-29).
- **Alternatywy:** osobna aplikacja desktopowa (Swing/JavaFX), odrzucona: dodatkowy interfejs
  do utrzymania, a REST + przeglądarka lub Postman da ten sam efekt.
