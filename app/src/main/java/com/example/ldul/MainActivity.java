package com.example.ldul;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import androidx.core.app.ActivityCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.example.ldul.auth.SupabaseAuthManager;
import com.example.ldul.data.MainRepository;
import com.example.ldul.databinding.ActivityMainBinding;
import com.example.ldul.notifications.ReminderScheduler;
import com.example.ldul.ui.assistant.GeminiAssistantBottomSheet;
import com.example.ldul.ui.auth.AuthActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;
    private MainRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SupabaseAuthManager authManager = new SupabaseAuthManager(this);
        if (!authManager.isLoggedIn()) {
            Intent intent = new Intent(this, AuthActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        safelyInitializeServices();

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNavigation, navController);
        }

        binding.fabAiHelper.setOnClickListener(v -> {
            GeminiAssistantBottomSheet sheet = new GeminiAssistantBottomSheet();
            sheet.show(getSupportFragmentManager(), "gemini_assistant");
        });
    }

    private void safelyInitializeServices() {
        try {
            repository = new MainRepository(getApplication());
            repository.refreshDailyStreak("Python Learner");
            ReminderScheduler.createNotificationChannel(this);
            ReminderScheduler.scheduleDailyReminder(this);
            requestNotificationPermissionIfNeeded();
        } catch (Throwable t) {
            // Keep the app usable even if optional startup services fail.
            Log.e(TAG, "Non-fatal startup init failure", t);
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    1122);
        }
    }
}