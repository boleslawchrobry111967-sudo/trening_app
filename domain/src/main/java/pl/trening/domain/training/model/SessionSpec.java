package pl.trening.domain.training.model;

import java.util.List;

/** Serie jednego ćwiczenia w jednej sesji (np. A1). Każda seria może być inna. */
public record SessionSpec(List<SetSpec> sets) {
    public SessionSpec {
        sets = List.copyOf(sets);
    }
}
