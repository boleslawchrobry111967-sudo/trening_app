package pl.trening.domain.training.model;

import java.util.List;

/** Szablon planu (data-model.md: PlanTemplate). */
public record PlanTemplate(
        String id,
        String name,
        String description,
        List<CycleSlot> cycle,
        Integer durationCycles,
        OnEndAction onEnd,
        Double onEndIncrementKg,
        boolean builtIn,
        long updatedAt,
        boolean deleted) {

    public PlanTemplate {
        cycle = List.copyOf(cycle);
    }

    public double incrementPerRoundKg() {
        return onEnd == OnEndAction.REPEAT_WITH_INCREMENT && onEndIncrementKg != null ? onEndIncrementKg : 0.0;
    }
}
