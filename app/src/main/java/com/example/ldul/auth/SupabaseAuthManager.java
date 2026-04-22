package com.example.ldul.auth;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.ldul.BuildConfig;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SupabaseAuthManager {

    public static class AuthResult {
        public final boolean success;
        public final String message;
        public final String email;
        public final String fullName;
        public final String userId;

        public AuthResult(boolean success, String message, String email, String fullName, String userId) {
            this.success = success;
            this.message = message;
            this.email = email;
            this.fullName = fullName;
            this.userId = userId;
        }
    }

    private static final String PREFS = "ldul_auth";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "name";
    private static final String KEY_USER_ID = "user_id";

    private final SharedPreferences prefs;
    private final OkHttpClient client = new OkHttpClient();

    public SupabaseAuthManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isLoggedIn() {
        String token = prefs.getString(KEY_ACCESS, "");
        return token != null && !token.trim().isEmpty();
    }

    public String getSavedEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getSavedName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getSavedUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    public AuthResult login(String email, String password) {
        try {
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("password", password);

            String endpoint = BuildConfig.SUPABASE_URL + "/auth/v1/token?grant_type=password";
            Request request = new Request.Builder()
                    .url(endpoint)
                    .post(RequestBody.create(body.toString(), MediaType.parse("application/json")))
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    return new AuthResult(false, "Login failed: " + response.code(), "", "", "");
                }

                JSONObject json = new JSONObject(response.body().string());
                String accessToken = json.optString("access_token", "");
                String refreshToken = json.optString("refresh_token", "");
                JSONObject user = json.optJSONObject("user");
                String userEmail = user != null ? user.optString("email", email) : email;
                String userId = user != null ? user.optString("id", "") : "";

                String fullName = "Python Learner";
                if (user != null) {
                    JSONObject metadata = user.optJSONObject("user_metadata");
                    if (metadata != null) {
                        fullName = metadata.optString("full_name", fullName);
                    }
                }

                saveSession(accessToken, refreshToken, userEmail, fullName, userId);
                return new AuthResult(true, "Login successful", userEmail, fullName, userId);
            }
        } catch (Exception e) {
            return new AuthResult(false, "Login failed: " + e.getMessage(), "", "", "");
        }
    }

    public AuthResult signUp(String fullName, String email, String password) {
        try {
            JSONObject metadata = new JSONObject();
            metadata.put("full_name", fullName);

            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("password", password);
            body.put("data", metadata);

            String endpoint = BuildConfig.SUPABASE_URL + "/auth/v1/signup";
            Request request = new Request.Builder()
                    .url(endpoint)
                    .post(RequestBody.create(body.toString(), MediaType.parse("application/json")))
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    return new AuthResult(false, "Sign up failed: " + response.code(), "", "", "");
                }

                JSONObject json = new JSONObject(response.body().string());
                String accessToken = json.optString("access_token", "");
                String refreshToken = json.optString("refresh_token", "");
                JSONObject user = json.optJSONObject("user");
                String userEmail = user != null ? user.optString("email", email) : email;
                String userId = user != null ? user.optString("id", "") : "";

                if (accessToken == null || accessToken.trim().isEmpty()) {
                    // Email confirmation flow may not issue token immediately.
                    return new AuthResult(false, "Sign up created. Please verify email then login.", userEmail, fullName, userId);
                }

                saveSession(accessToken, refreshToken, userEmail, fullName, userId);
                return new AuthResult(true, "Sign up successful", userEmail, fullName, userId);
            }
        } catch (Exception e) {
            return new AuthResult(false, "Sign up failed: " + e.getMessage(), "", "", "");
        }
    }

    public void signOut() {
        String token = prefs.getString(KEY_ACCESS, "");
        if (token != null && !token.trim().isEmpty()) {
            try {
                String endpoint = BuildConfig.SUPABASE_URL + "/auth/v1/logout";
                Request request = new Request.Builder()
                        .url(endpoint)
                        .post(RequestBody.create("{}", MediaType.parse("application/json")))
                        .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                        .addHeader("Authorization", "Bearer " + token)
                        .addHeader("Content-Type", "application/json")
                        .build();
                Response response = client.newCall(request).execute();
                if (response != null) {
                    response.close();
                }
            } catch (IOException ignored) {
            }
        }

        prefs.edit().clear().apply();
    }

    private void saveSession(String accessToken,
                             String refreshToken,
                             String email,
                             String fullName,
                             String userId) {
        prefs.edit()
                .putString(KEY_ACCESS, accessToken)
                .putString(KEY_REFRESH, refreshToken)
                .putString(KEY_EMAIL, email)
                .putString(KEY_NAME, fullName)
                .putString(KEY_USER_ID, userId)
                .apply();
    }
}
