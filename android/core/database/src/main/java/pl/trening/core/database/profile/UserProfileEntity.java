package pl.trening.core.database.profile;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import pl.trening.domain.common.UserProfile;
import pl.trening.domain.common.WeightUnit;

/** Tabela profilu (data-model.md: UserProfile). Jeden rekord na urządzeniu. */
@Entity(tableName = "user_profile")
public class UserProfileEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String name = "";
    @NonNull public WeightUnit unit = WeightUnit.KG;
    public Double bodyWeightKg;
    public long updatedAt;
    public boolean deleted;

    public static UserProfileEntity from(UserProfile p) {
        UserProfileEntity e = new UserProfileEntity();
        e.id = p.id();
        e.name = p.name();
        e.unit = p.unit();
        e.bodyWeightKg = p.bodyWeightKg();
        e.updatedAt = p.updatedAt();
        e.deleted = p.deleted();
        return e;
    }

    public UserProfile toDomain() {
        return new UserProfile(id, name, unit, bodyWeightKg, updatedAt, deleted);
    }
}
