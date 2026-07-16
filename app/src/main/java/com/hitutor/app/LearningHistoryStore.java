package com.hitutor.app;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

final class LearningHistoryStore {
    private static final String PREF_KEY = "learning_question_history";
    private static final int MAX_RECORDS = 8;

    private LearningHistoryStore() {}

    static void add(SharedPreferences prefs, String source, String question, String answer) {
        try {
            JSONArray previous = recent(prefs);
            JSONArray updated = new JSONArray();
            updated.put(new JSONObject()
                .put("source", source)
                .put("question", truncate(question, 500))
                .put("answer", truncate(answer, 2_000))
                .put("createdAt", System.currentTimeMillis()));
            for (int index = 0; index < previous.length() && updated.length() < MAX_RECORDS; index++) {
                JSONObject record = previous.optJSONObject(index);
                if (record != null) updated.put(record);
            }
            prefs.edit().putString(PREF_KEY, updated.toString()).remove("learning_ai_review").apply();
        } catch (Exception ignored) {
        }
    }

    static JSONArray recent(SharedPreferences prefs) {
        try {
            return new JSONArray(prefs.getString(PREF_KEY, "[]"));
        } catch (Exception ignored) {
            return new JSONArray();
        }
    }

    static String analysisInput(SharedPreferences prefs) {
        JSONArray compact = new JSONArray();
        JSONArray records = recent(prefs);
        for (int index = 0; index < records.length(); index++) {
            JSONObject record = records.optJSONObject(index);
            if (record == null) continue;
            try {
                compact.put(new JSONObject()
                    .put("source", record.optString("source"))
                    .put("question", record.optString("question"))
                    .put("answer", record.optString("answer")));
            } catch (Exception ignored) {
            }
        }
        return compact.toString();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }
}
