package com.example.ldul.ui.lesson;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.ldul.data.MainRepository;
import com.example.ldul.data.entity.Lesson;
import java.util.List;

public class LessonViewModel extends AndroidViewModel {
    private final MainRepository repository;

    public LessonViewModel(Application application) {
        super(application);
        repository = new MainRepository(application);
    }

    public LiveData<Lesson> getLessonByLevel(int levelId) {
        return repository.getLessonByLevel(levelId);
    }

    public void insertLessons(List<Lesson> lessons) {
        repository.insertLessons(lessons);
    }
}