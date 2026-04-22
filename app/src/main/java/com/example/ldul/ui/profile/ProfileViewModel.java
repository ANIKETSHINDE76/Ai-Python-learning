package com.example.ldul.ui.profile;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.ldul.data.MainRepository;
import com.example.ldul.data.entity.Level;
import com.example.ldul.data.entity.User;
import java.util.List;

public class ProfileViewModel extends AndroidViewModel {
    private final MainRepository repository;
    private final LiveData<User> user;
    private final LiveData<List<Level>> levels;

    public ProfileViewModel(Application application) {
        super(application);
        repository = new MainRepository(application);
        user = repository.getUser();
        levels = repository.getAllLevels();
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<List<Level>> getLevels() {
        return levels;
    }

    public void initUser(String name) {
        repository.insertUser(new User(name));
    }

    public void upsertUserFromAuth(String name, String email, String userId) {
        repository.upsertUserFromAuth(name, email, userId);
    }

    public void clearUser() {
        repository.clearUser();
    }
}