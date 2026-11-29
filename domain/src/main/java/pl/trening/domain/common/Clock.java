package pl.trening.domain.common;

import java.time.LocalDate;

/** Źródło czasu; w testach podmieniane na stały czas. */
public interface Clock {
    /** Bieżący czas w milisekundach od epoki. */
    long nowMillis();

    /** Dzisiejsza data w strefie użytkownika. */
    LocalDate today();

    static Clock system() {
        return new Clock() {
            @Override public long nowMillis() { return System.currentTimeMillis(); }
            @Override public LocalDate today() { return LocalDate.now(); }
        };
    }
}
