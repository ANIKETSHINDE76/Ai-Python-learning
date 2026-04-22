package com.example.ldul.data;

import com.example.ldul.BuildConfig;
import com.example.ldul.data.entity.Question;
import org.json.JSONArray;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class SupabaseQuestionSyncService {

    public static class SyncResult {
        public final boolean success;
        public final String message;

        public SyncResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }

    private final MainRepository repository;
    private final OkHttpClient httpClient = new OkHttpClient();

    public SupabaseQuestionSyncService(MainRepository repository) {
        this.repository = repository;
    }

    public SyncResult syncAllLevels() {
        if (BuildConfig.SUPABASE_URL == null || BuildConfig.SUPABASE_URL.trim().isEmpty()) {
            return new SyncResult(false, "Missing SUPABASE_URL in Gradle properties.");
        }

        int totalQuestions = 0;
        Map<Integer, List<Question>> staged = new HashMap<>();
        for (int levelId = 1; levelId <= 10; levelId++) {
            try {
                String csvText = downloadLevelCsv(levelId);
                List<Question> parsed = parseLevelCsv(levelId, csvText);
                if (parsed.isEmpty()) {
                    return new SyncResult(false, "No questions found in level" + levelId + ".csv");
                }
                staged.put(levelId, parsed);
                totalQuestions += parsed.size();
            } catch (Exception e) {
                return new SyncResult(false, "Level " + levelId + " failed: " + e.getMessage());
            }
        }

        // Replace full local cache only after all levels are parsed successfully.
        repository.replaceAllQuestionsFromSupabase(staged);

        return new SyncResult(true, "Synced " + totalQuestions + " questions from Supabase.");
    }

    private String downloadLevelCsv(int levelId) throws IOException {
        String base = BuildConfig.SUPABASE_URL.endsWith("/")
                ? BuildConfig.SUPABASE_URL.substring(0, BuildConfig.SUPABASE_URL.length() - 1)
                : BuildConfig.SUPABASE_URL;
        String path = BuildConfig.SUPABASE_LEVELS_ROOT + "/level" + levelId + ".csv";
        String url = base + "/storage/v1/object/public/" + BuildConfig.SUPABASE_BUCKET + "/" + path;

        Request.Builder builder = new Request.Builder().url(url).get();
        if (BuildConfig.SUPABASE_ANON_KEY != null && !BuildConfig.SUPABASE_ANON_KEY.trim().isEmpty()) {
            builder.addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY);
            builder.addHeader("Authorization", "Bearer " + BuildConfig.SUPABASE_ANON_KEY);
        }

        try (Response response = httpClient.newCall(builder.build()).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("HTTP " + response.code() + " for " + path);
            }
            return response.body().string();
        }
    }

    private List<Question> parseLevelCsv(int levelId, String csvText) {
        List<Question> list = new ArrayList<>();
        String[] lines = csvText.split("\\r?\\n");

        // Expected formats:
        // Non-compiler rows:
        // type,questionText,option1,option2,option3,option4,answer,expectedOutput
        // Compiler rows (no options):
        // type,questionText,answer[,expectedOutput]
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            List<String> cols = splitCsvLine(line);
            String type = cols.get(0).trim();
            if (type.isEmpty()) {
                throw new IllegalArgumentException("Invalid CSV format in level" + levelId + ".csv at line " + (i + 1) + ": missing type");
            }

            String questionText;
            String option1 = "";
            String option2 = "";
            String option3 = "";
            String option4 = "";
            String answer;
            String expectedOutput;

            if (type.equalsIgnoreCase("compiler")) {
                if (cols.size() == 3 || cols.size() == 4) {
                    questionText = cols.get(1).trim();
                    answer = cols.get(2).trim();
                    expectedOutput = cols.size() == 4 ? cols.get(3).trim() : "";
                } else if (cols.size() == 8) {
                    // Backward compatibility with old 8-column format.
                    questionText = cols.get(1).trim();
                    answer = cols.get(6).trim();
                    expectedOutput = cols.get(7).trim();
                } else {
                    throw new IllegalArgumentException(
                            "Invalid compiler CSV format in level" + levelId + ".csv at line " + (i + 1)
                                    + ": expected 3 or 4 columns (type,questionText,answer[,expectedOutput]), got " + cols.size());
                }

                if (expectedOutput.isEmpty()) {
                    expectedOutput = answer;
                }
            } else {
                if (cols.size() != 8) {
                    throw new IllegalArgumentException(
                            "Invalid CSV format in level" + levelId + ".csv at line " + (i + 1)
                                    + ": expected 8 columns (type,questionText,option1,option2,option3,option4,answer,expectedOutput), got "
                                    + cols.size());
                }

                questionText = cols.get(1).trim();
                option1 = cols.get(2).trim();
                option2 = cols.get(3).trim();
                option3 = cols.get(4).trim();
                option4 = cols.get(5).trim();
                answer = cols.get(6).trim();
                expectedOutput = cols.get(7).trim();
            }

            JSONArray options = new JSONArray();
            options.put(option1);
            options.put(option2);
            options.put(option3);
            options.put(option4);

            list.add(new Question(levelId, type, questionText, options.toString(), answer, expectedOutput));
        }
        return list;
    }

    private List<String> splitCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }

        result.add(current.toString());
        return result;
    }
}
