package pl.trening.domain.common;

import java.util.UUID;

/** Identyfikatory nadawane na urządzeniu (constitution.md, zasada V). */
public final class Ids {
    private Ids() {}

    public static String newId() {
        return UUID.randomUUID().toString();
    }
}
