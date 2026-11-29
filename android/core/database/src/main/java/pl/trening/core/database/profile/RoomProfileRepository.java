package pl.trening.core.database.profile;

import java.util.Optional;
import pl.trening.domain.common.ProfileRepository;
import pl.trening.domain.common.UserProfile;

/** Adapter Room portu {@link ProfileRepository}. Wywoływać poza wątkiem UI. */
public final class RoomProfileRepository implements ProfileRepository {
    private final UserProfileDao dao;

    public RoomProfileRepository(UserProfileDao dao) {
        this.dao = dao;
    }

    @Override public Optional<UserProfile> find() {
        UserProfileEntity e = dao.find();
        return e == null ? Optional.empty() : Optional.of(e.toDomain());
    }

    @Override public void save(UserProfile profile) {
        dao.upsert(UserProfileEntity.from(profile));
    }
}
