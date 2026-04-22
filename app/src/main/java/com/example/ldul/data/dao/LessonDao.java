package com.example.ldul.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.ldul.data.entity.Lesson;
import java.util.List;

@Dao
public interface LessonDao {
    @Query("SELECT * FROM lessons WHERE levelId = :levelId ORDER BY id ASC LIMIT 1")
    LiveData<Lesson> getLessonByLevel(int levelId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Lesson> lessons);
}