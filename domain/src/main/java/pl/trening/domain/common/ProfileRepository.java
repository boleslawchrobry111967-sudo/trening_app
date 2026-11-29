package pl.trening.domain.common;

import java.util.Optional;

/** Port: profil użytkownika (rdzeń aplikacji, wspólny dla modułów). */
public interface ProfileRepository {
    Optional<UserProfile> find();

    void save(UserProfile profile);
}
