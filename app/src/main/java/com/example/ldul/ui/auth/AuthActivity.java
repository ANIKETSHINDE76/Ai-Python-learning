package com.example.ldul.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ldul.MainActivity;
import com.example.ldul.auth.SupabaseAuthManager;
import com.example.ldul.data.MainRepository;
import com.example.ldul.databinding.ActivityAuthBinding;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private SupabaseAuthManager authManager;
    private MainRepository repository;
    private boolean loginMode = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authManager = new SupabaseAuthManager(this);
        repository = new MainRepository(getApplication());

        if (authManager.isLoggedIn()) {
            goToMain();
            return;
        }

        setupUi();
    }

    private void setupUi() {
        renderMode();

        binding.textSwitchMode.setOnClickListener(v -> {
            loginMode = !loginMode;
            renderMode();
        });

        binding.buttonAuthSubmit.setOnClickListener(v -> submitAuth());
    }

    private void renderMode() {
        binding.inputFullName.setVisibility(loginMode ? View.GONE : View.VISIBLE);
        binding.textAuthTitle.setText(loginMode ? getString(com.example.ldul.R.string.login_title) : getString(com.example.ldul.R.string.signup_title));
        binding.buttonAuthSubmit.setText(loginMode ? getString(com.example.ldul.R.string.login_cta) : getString(com.example.ldul.R.string.signup_cta));
        binding.textSwitchMode.setText(loginMode ? getString(com.example.ldul.R.string.switch_to_signup) : getString(com.example.ldul.R.string.switch_to_login));
    }

    private void submitAuth() {
        String name = binding.inputFullName.getText() == null ? "" : binding.inputFullName.getText().toString().trim();
        String email = binding.inputEmail.getText() == null ? "" : binding.inputEmail.getText().toString().trim();
        String password = binding.inputPassword.getText() == null ? "" : binding.inputPassword.getText().toString();

        if (!loginMode && TextUtils.isEmpty(name)) {
            binding.inputFullName.setError(getString(com.example.ldul.R.string.error_full_name_required));
            return;
        }

        if (TextUtils.isEmpty(email)) {
            binding.inputEmail.setError(getString(com.example.ldul.R.string.error_email_required));
            return;
        }

        if (TextUtils.isEmpty(password) || password.length() < 6) {
            binding.inputPassword.setError(getString(com.example.ldul.R.string.error_password_short));
            return;
        }

        setBusy(true);
        new Thread(() -> {
            SupabaseAuthManager.AuthResult result = loginMode
                    ? authManager.login(email, password)
                    : authManager.signUp(name, email, password);

            runOnUiThread(() -> {
                setBusy(false);
                if (!result.success) {
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show();
                    return;
                }

                String finalName = (result.fullName == null || result.fullName.trim().isEmpty())
                        ? (loginMode ? "Python Learner" : name)
                        : result.fullName;
                repository.upsertUserFromAuth(finalName, result.email, result.userId);
                Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show();
                goToMain();
            });
        }).start();
    }

    private void setBusy(boolean busy) {
        binding.buttonAuthSubmit.setEnabled(!busy);
        binding.textSwitchMode.setEnabled(!busy);
        binding.progressAuth.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
