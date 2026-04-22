package com.example.ldul.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.ldul.data.entity.Level;
import java.util.List;

@Dao
public interface LevelDao {
    @Query("SELECT * FROM levels ORDER BY id ASC")
    LiveData<List<Level>> getAllLevels();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Level> levels);

    @Query("UPDATE levels SET unlocked = :unlocked WHERE id = :levelId")
    void updateUnlockStatus(int levelId, boolean unlocked);
}