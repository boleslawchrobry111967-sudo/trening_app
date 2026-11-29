package pl.trening.core.database;

import java.util.concurrent.Callable;

/** Uruchamia operację w jednej transakcji bazy (import szablonu, kopia zapasowa). */
public interface TransactionRunner {
    <T> T inTransaction(Callable<T> work);

    default void run(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }
}
