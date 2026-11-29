# CLAUDE.md

- Projekt prowadzony metodą Spec Kit. Zasady nadrzędne: `.specify/memory/constitution.md`.
- Specyfikacje, plany i dokumentacja po polsku.
- Bieżąca funkcja: `specs/001-modul-trening/` (spec, plan, research, data-model, contracts, quickstart).
- Rozstrzygnięte 2026-11-29: brak współdzielenia w v1, Spring Boot w etapie 2, jeden telefon na użytkownika,
  dystrybucja APK a później Google Play, aplikacja Android w Javie 17 (widoki XML, Room, Hilt, MVVM).
- Logika w `domain/` (czysta Java 17, bez Androida i Springa, porty repozytoriów, testy na PC: `./gradlew :domain:test`).
  Aplikacja w `android/` (moduły `app`, `core:*`, `feature:training`) tylko UI + adaptery Room. Przyszłe REST: `contracts/rest-api.md`.
- Sercem aplikacji są plany treningowe: biblioteka treningów, szablony planów w JSON (`contracts/plan-template-format.md`),
  progresja TABLE/LINEAR/PERCENT z ręczną korektą, kalendarz przesuwany po opuszczonym treningu. Intensywność w RIR.
- Bolesław zbiera dalsze pomysły na funkcje; nie zaczynaj `/speckit-implement`, dopóki nie potwierdzi listy funkcji.
- Zadania: `specs/001-modul-trening/tasks.md` (T001–T073, MVP = T001–T052).
