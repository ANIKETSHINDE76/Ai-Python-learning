package com.example.ldul.ui.quiz;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.ldul.data.MainRepository;
import com.example.ldul.data.entity.Question;
import java.util.List;

public class QuizViewModel extends AndroidViewModel {
    private final MainRepository repository;

    public QuizViewModel(Application application) {
        super(application);
        repository = new MainRepository(application);
    }

    public LiveData<List<Question>> getQuestionsByLevel(int levelId) {
        return repository.getQuestionsByLevel(levelId);
    }

    public void insertQuestions(List<Question> questions) {
        repository.insertQuestions(questions);
    }

    public void unlockNextLevel(int currentLevelId) {
        repository.unlockLevel(currentLevelId + 1);
    }
}