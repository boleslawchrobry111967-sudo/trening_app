package pl.trening.core.common;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Wątek bazy danych: zapisy i odczyty poza wątkiem UI (constitution.md, zasada III). */
@Singleton
public final class AppExecutors {
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> new Thread(r, "trening-io"));

    @Inject
    public AppExecutors() {}

    public ExecutorService io() {
        return io;
    }
}
