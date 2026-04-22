package com.example.ldul.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.ldul.data.entity.Question;
import java.util.List;

@Dao
public interface QuestionDao {
    @Query("SELECT * FROM questions WHERE levelId = :levelId ORDER BY id ASC LIMIT 10")
    LiveData<List<Question>> getQuestionsByLevel(int levelId);

    @Query("DELETE FROM questions WHERE levelId = :levelId")
    void deleteByLevel(int levelId);

    @Query("DELETE FROM questions")
    void deleteAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Question> questions);
}