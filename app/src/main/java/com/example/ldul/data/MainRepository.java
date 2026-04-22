package com.example.ldul.data;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.ldul.data.dao.LessonDao;
import com.example.ldul.data.dao.LevelDao;
import com.example.ldul.data.dao.QuestionDao;
import com.example.ldul.data.dao.UserDao;
import com.example.ldul.data.entity.Lesson;
import com.example.ldul.data.entity.Level;
import com.example.ldul.data.entity.Question;
import com.example.ldul.data.entity.User;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class MainRepository {
    private final AppDatabase db;
    private final UserDao userDao;
    private final LevelDao levelDao;
    private final LessonDao lessonDao;
    private final QuestionDao questionDao;

    public MainRepository(Application application) {
        db = AppDatabase.getDatabase(application);
        userDao = db.userDao();
        levelDao = db.levelDao();
        lessonDao = db.lessonDao();
        questionDao = db.questionDao();
    }

    public LiveData<User> getUser() {
        return userDao.getUser();
    }

    public void insertUser(User user) {
        AppDatabase.databaseWriteExecutor.execute(() -> userDao.insert(user));
    }

    public void updateUser(User user) {
        AppDatabase.databaseWriteExecutor.execute(() -> userDao.update(user));
    }

    public void upsertUserFromAuth(String name, String email, String supabaseUserId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            User user = userDao.getUserSync();
            if (user == null) {
                userDao.insert(new User(name, email, supabaseUserId));
            } else {
                user.name = name;
                user.email = email;
                user.supabaseUserId = supabaseUserId;
                userDao.update(user);
            }
        });
    }

    public void clearUser() {
        AppDatabase.databaseWriteExecutor.execute(userDao::deleteAll);
    }

    public LiveData<List<Level>> getAllLevels() {
        return levelDao.getAllLevels();
    }

    public void insertLevels(List<Level> levels) {
        AppDatabase.databaseWriteExecutor.execute(() -> levelDao.insertAll(levels));
    }

    public void unlockLevel(int levelId) {
        AppDatabase.databaseWriteExecutor.execute(() -> levelDao.updateUnlockStatus(levelId, true));
    }

    public LiveData<Lesson> getLessonByLevel(int levelId) {
        return lessonDao.getLessonByLevel(levelId);
    }

    public void insertLessons(List<Lesson> lessons) {
        AppDatabase.databaseWriteExecutor.execute(() -> lessonDao.insertAll(lessons));
    }

    public LiveData<List<Question>> getQuestionsByLevel(int levelId) {
        return questionDao.getQuestionsByLevel(levelId);
    }

    public void insertQuestions(List<Question> questions) {
        AppDatabase.databaseWriteExecutor.execute(() -> questionDao.insertAll(questions));
    }

    public void replaceQuestionsForLevel(int levelId, List<Question> questions) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            questionDao.deleteByLevel(levelId);
            questionDao.insertAll(questions);
        });
    }

    public void clearAllQuestions() {
        AppDatabase.databaseWriteExecutor.execute(questionDao::deleteAll);
    }

    // Caller must invoke from a background thread.
    public void replaceAllQuestionsFromSupabase(Map<Integer, List<Question>> stagedByLevel) {
        db.runInTransaction(() -> {
            questionDao.deleteAll();
            for (Map.Entry<Integer, List<Question>> entry : stagedByLevel.entrySet()) {
                questionDao.insertAll(entry.getValue());
            }
        });
    }

    public void refreshDailyStreak(String defaultUserName) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            User user = userDao.getUserSync();
            long today = getTodayStartMillis();

            if (user == null) {
                User newUser = new User(defaultUserName);
                newUser.streak = 1;
                newUser.maxStreak = 1;
                newUser.lastLoginDate = today;
                userDao.insert(newUser);
                return;
            }

            if (user.lastLoginDate <= 0) {
                user.streak = Math.max(1, user.streak);
                user.maxStreak = Math.max(user.maxStreak, user.streak);
                user.lastLoginDate = today;
                userDao.update(user);
                return;
            }

            long diffDays = (today - user.lastLoginDate) / (24L * 60L * 60L * 1000L);
            if (diffDays <= 0) {
                return;
            }

            if (diffDays == 1) {
                user.streak += 1;
            } else {
                user.streak = 1;
            }

            user.maxStreak = Math.max(user.maxStreak, user.streak);
            user.lastLoginDate = today;
            userDao.update(user);
        });
    }

    private long getTodayStartMillis() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}