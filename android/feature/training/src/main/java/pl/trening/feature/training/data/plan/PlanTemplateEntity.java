package pl.trening.feature.training.data.plan;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.List;
import java.util.stream.Collectors;
import pl.trening.domain.training.model.CycleSlot;
import pl.trening.domain.training.model.OnEndAction;
import pl.trening.domain.training.model.PlanTemplate;

/** Tabela szablonów planów (data-model.md: PlanTemplate). Cykl jako JSON: lista workoutId albo "REST". */
@Entity(tableName = "plan_template")
public class PlanTemplateEntity {
    static final String REST = "REST";
    private static final Gson GSON = new Gson();

    @PrimaryKey @NonNull public String id = "";
    @NonNull public String name = "";
    public String description;
    @NonNull public String cycle = "[]";
    public Integer durationCycles;
    @NonNull public OnEndAction onEnd = OnEndAction.STOP;
    public Double onEndIncrementKg;
    public boolean builtIn;
    public long updatedAt;
    public boolean deleted;

    public static PlanTemplateEntity from(PlanTemplate t) {
        PlanTemplateEntity e = new PlanTemplateEntity();
        e.id = t.id();
        e.name = t.name();
        e.description = t.description();
        e.cycle = GSON.toJson(t.cycle().stream().map(s -> s.isRest() ? REST : s.workoutId())
                .collect(Collectors.toList()));
        e.durationCycles = t.durationCycles();
        e.onEnd = t.onEnd();
        e.onEndIncrementKg = t.onEndIncrementKg();
        e.builtIn = t.builtIn();
        e.updatedAt = t.updatedAt();
        e.deleted = t.deleted();
        return e;
    }

    public PlanTemplate toDomain() {
        List<String> slots = GSON.fromJson(cycle, new TypeToken<List<String>>() {}.getType());
        List<CycleSlot> cycleSlots = slots.stream()
                .map(s -> REST.equals(s) ? CycleSlot.REST : CycleSlot.workout(s))
                .collect(Collectors.toList());
        return new PlanTemplate(id, name, description, cycleSlots, durationCycles, onEnd, onEndIncrementKg, builtIn,
                updatedAt, deleted);
    }
}
