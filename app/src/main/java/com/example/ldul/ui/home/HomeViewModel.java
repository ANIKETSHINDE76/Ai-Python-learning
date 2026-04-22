package com.example.ldul.ui.home;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.ldul.data.AppDatabase;
import com.example.ldul.data.MainRepository;
import com.example.ldul.data.SupabaseQuestionSyncService;
import com.example.ldul.data.entity.Level;
import com.example.ldul.data.entity.User;
import java.util.List;

public class HomeViewModel extends AndroidViewModel {
    private final MainRepository repository;
    private final LiveData<List<Level>> allLevels;
    private final LiveData<User> user;
    private final MutableLiveData<String> syncStatus = new MutableLiveData<>();

    public HomeViewModel(Application application) {
        super(application);
        repository = new MainRepository(application);
        allLevels = repository.getAllLevels();
        user = repository.getUser();
    }

    public LiveData<List<Level>> getAllLevels() {
        return allLevels;
    }

    public LiveData<User> getUser() {
        return user;
    }

    public void insertInitialData(List<Level> levels) {
        repository.insertLevels(levels);
    }

    public LiveData<String> getSyncStatus() {
        return syncStatus;
    }

    public void syncQuestionsFromSupabase() {
        syncStatus.setValue("Refreshing question bank...");
        AppDatabase.databaseWriteExecutor.execute(() -> {
            SupabaseQuestionSyncService service = new SupabaseQuestionSyncService(repository);
            SupabaseQuestionSyncService.SyncResult result = service.syncAllLevels();
            syncStatus.postValue(result.message);
        });
    }
}