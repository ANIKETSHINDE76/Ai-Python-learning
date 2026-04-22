package com.example.ldul.ai;

import com.example.ldul.BuildConfig;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiChatService {

    public interface Callback {
        void onSuccess(String text);
        void onError(String message);
    }

    private static final MediaType JSON = MediaType.parse("application/json");
        private static final String API_BASE = "https://generativelanguage.googleapis.com/v1/models/";
        private static final String[] MODEL_CANDIDATES = new String[]{
            "gemini-2.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-1.5-flash"
        };

    private static final String ASSISTANT_INSTRUCTION =
            "You are LDUL learning assistant for beginner Python. Keep answers clear and concise. " +
            "If the learner seems wrong, explain why it is wrong and provide the correct answer with a short example. " +
            "After each answer, ask exactly one short follow-up question to check understanding.";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    public boolean hasApiKey() {
        return BuildConfig.GEMINI_API_KEY != null && !BuildConfig.GEMINI_API_KEY.trim().isEmpty();
    }

    public void askAsync(List<String> history, String userMessage, Callback callback) {
        new Thread(() -> {
            try {
                if (!hasApiKey()) {
                    callback.onError("Gemini API key missing. Please check your gradle.properties.");
                    return;
                }

                JSONObject requestJson = buildRequest(history, userMessage);
                String lastError = "";
                boolean quotaExceeded = false;

                for (String model : MODEL_CANDIDATES) {
                    String url = API_BASE + model + ":generateContent?key=" + BuildConfig.GEMINI_API_KEY;

                    Request request = new Request.Builder()
                            .url(url)
                            .post(RequestBody.create(requestJson.toString(), JSON))
                            .build();

                    try (Response response = client.newCall(request).execute()) {
                        String raw = response.body() == null ? "" : response.body().string();

                        if (response.isSuccessful()) {
                            String text = extractText(raw);
                            if (text != null && !text.trim().isEmpty()) {
                                callback.onSuccess(text);
                                return;
                            }
                            lastError = "Empty response from " + model;
                            continue;
                        }

                        String err = extractApiError(raw);
                        lastError = model + " -> " + err;

                        if (response.code() == 429 || containsIgnoreCase(err, "RESOURCE_EXHAUSTED")) {
                            quotaExceeded = true;
                        }

                        // Try next model for 404 model-not-found or unsupported-method errors.
                        if (response.code() == 404 || containsIgnoreCase(err, "not found") || containsIgnoreCase(err, "not supported for generateContent")) {
                            continue;
                        }

                        // Stop on non-recoverable errors (invalid key/payload/permissions).
                        break;
                    }
                }

                if (quotaExceeded) {
                    callback.onError("Quota exceeded for this key on available models. Use AI Studio free-tier limits and retry later.");
                } else {
                    callback.onError("Error: " + (lastError.isEmpty() ? "No model could generate a response." : lastError));
                }
            } catch (IOException ioe) {
                callback.onError("Network error: " + ioe.getMessage());
            } catch (Exception e) {
                callback.onError("Unexpected error: " + e.getMessage());
            }
        }).start();
    }

    private JSONObject buildRequest(List<String> history, String userMessage) throws Exception {
        JSONObject root = new JSONObject();
        JSONArray contents = new JSONArray();

        boolean instructionAdded = false;

        // Process history
        for (String turn : history) {
            JSONObject item = new JSONObject();
            if (turn.startsWith("Learner: ")) {
                item.put("role", "user");
                String text = turn.substring("Learner: ".length());
                if (!instructionAdded) {
                    text = ASSISTANT_INSTRUCTION + "\n\nUser Question: " + text;
                    instructionAdded = true;
                }
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("text", text));
                item.put("parts", parts);
                contents.put(item);
            } else if (turn.startsWith("Assistant: ")) {
                item.put("role", "model");
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("text", turn.substring("Assistant: ".length())));
                item.put("parts", parts);
                contents.put(item);
            }
        }

        // Current user message
        JSONObject current = new JSONObject();
        current.put("role", "user");
        String finalMsg = userMessage;
        if (!instructionAdded) {
            finalMsg = ASSISTANT_INSTRUCTION + "\n\nUser Question: " + finalMsg;
        }
        JSONArray currentParts = new JSONArray();
        currentParts.put(new JSONObject().put("text", finalMsg));
        current.put("parts", currentParts);
        contents.put(current);

        root.put("contents", contents);

        JSONObject generationConfig = new JSONObject();
        generationConfig.put("temperature", 0.7);
        generationConfig.put("maxOutputTokens", 1024);
        root.put("generationConfig", generationConfig);

        return root;
    }

    private String extractText(String raw) {
        try {
            JSONObject json = new JSONObject(raw);
            JSONArray candidates = json.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) return null;

            JSONObject first = candidates.optJSONObject(0);
            if (first == null) return null;
            
            JSONObject content = first.optJSONObject("content");
            if (content == null) return null;
            
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null || parts.length() == 0) return null;

            StringBuilder output = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) {
                JSONObject p = parts.optJSONObject(i);
                if (p != null) {
                    String t = p.optString("text", "");
                    if (!t.isEmpty()) {
                        if (output.length() > 0) output.append("\n");
                        output.append(t);
                    }
                }
            }
            return output.toString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String extractApiError(String raw) {
        try {
            JSONObject json = new JSONObject(raw);
            JSONObject error = json.optJSONObject("error");
            if (error == null) return "Unknown API Error: " + raw;
            return error.optString("message", "No message");
        } catch (Exception ignored) {
            return raw;
        }
    }

    private boolean containsIgnoreCase(String source, String needle) {
        if (source == null || needle == null) return false;
        return source.toLowerCase().contains(needle.toLowerCase());
    }
}
