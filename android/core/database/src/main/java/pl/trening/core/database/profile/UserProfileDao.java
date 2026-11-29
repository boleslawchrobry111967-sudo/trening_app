package pl.trening.core.database.profile;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

@Dao
public interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE deleted = 0 ORDER BY updatedAt DESC LIMIT 1")
    UserProfileEntity find();

    @Upsert
    void upsert(UserProfileEntity profile);
}
