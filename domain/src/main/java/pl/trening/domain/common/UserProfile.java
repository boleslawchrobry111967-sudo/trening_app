package pl.trening.domain.common;

import java.util.ArrayList;
import java.util.List;

/** Profil użytkownika, jeden na urządzeniu (data-model.md: UserProfile). */
public record UserProfile(String id, String name, WeightUnit unit, Double bodyWeightKg, long updatedAt,
                          boolean deleted) {

    /** Walidacja wg data-model.md: imię 1–50 znaków, masa ciała > 0. */
    public static List<String> validate(String name, Double bodyWeightKg) {
        List<String> errors = new ArrayList<>();
        if (name == null || name.trim().isEmpty() || name.trim().length() > 50) {
            errors.add("Imię musi mieć 1–50 znaków");
        }
        if (bodyWeightKg != null && bodyWeightKg <= 0) {
            errors.add("Masa ciała musi być większa od zera");
        }
        return errors;
    }
}
