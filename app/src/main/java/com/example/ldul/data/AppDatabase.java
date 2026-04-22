package com.example.ldul.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.ldul.data.dao.LessonDao;
import com.example.ldul.data.dao.LevelDao;
import com.example.ldul.data.dao.QuestionDao;
import com.example.ldul.data.dao.UserDao;
import com.example.ldul.data.entity.Lesson;
import com.example.ldul.data.entity.Level;
import com.example.ldul.data.entity.Question;
import com.example.ldul.data.entity.User;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {User.class, Level.class, Lesson.class, Question.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract UserDao userDao();
    public abstract LevelDao levelDao();
    public abstract LessonDao lessonDao();
    public abstract QuestionDao questionDao();

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "ldul_database")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}