package com.hitutor.app;

import android.graphics.Bitmap;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class QwenVisionClient {
    interface Callback {
        void onSuccess(String answer);
        void onError(String message);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private QwenVisionClient() {}

    static boolean isConfigured() {
        return BuildConfig.QWEN_API_KEY != null && !BuildConfig.QWEN_API_KEY.trim().isEmpty();
    }

    static void answer(Bitmap image, String question, String language, Callback callback) {
        EXECUTOR.execute(() -> {
            HttpURLConnection connection = null;
            try {
                ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
                image.compress(Bitmap.CompressFormat.JPEG, 84, imageBytes);
                String imageData = "data:image/jpeg;base64," + Base64.encodeToString(imageBytes.toByteArray(), Base64.NO_WRAP);

                String answerLanguage = language.equals("en") ? "English" : language.equals("id") ? "Bahasa Indonesia" : "简体中文";
                String systemPrompt = "你是 HiTutor 的拍照搜题老师。请认真识别题目图片，先说明识别到的题目，再分步骤讲解；"
                    + "不要只给最终答案，不确定或图片模糊时要明确说明。使用" + answerLanguage + "回答，适合学生阅读。";
                JSONArray userContent = new JSONArray()
                    .put(new JSONObject().put("type", "image_url").put("image_url", new JSONObject().put("url", imageData)))
                    .put(new JSONObject().put("type", "text").put("text", question));
                JSONArray messages = new JSONArray()
                    .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(new JSONObject().put("role", "user").put("content", userContent));
                JSONObject payload = new JSONObject()
                    .put("model", "qwen3.6-plus")
                    .put("messages", messages)
                    .put("enable_thinking", false)
                    .put("max_tokens", 1200)
                    .put("stream", false);

                String baseUrl = BuildConfig.QWEN_BASE_URL.replaceAll("/+$", "");
                connection = (HttpURLConnection) new URL(baseUrl + "/chat/completions").openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20_000);
                connection.setReadTimeout(90_000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Authorization", "Bearer " + BuildConfig.QWEN_API_KEY);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }

                int status = connection.getResponseCode();
                InputStream input = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
                String response = readAll(input);
                if (status < 200 || status >= 300) {
                    String apiMessage = "HTTP " + status;
                    try {
                        JSONObject error = new JSONObject(response).optJSONObject("error");
                        if (error != null) apiMessage = error.optString("message", apiMessage);
                    } catch (Exception ignored) {}
                    callback.onError(apiMessage);
                    return;
                }

                JSONObject message = new JSONObject(response)
                    .getJSONArray("choices").getJSONObject(0).getJSONObject("message");
                String answer = message.optString("content", "").trim();
                if (answer.isEmpty()) throw new IllegalStateException("模型没有返回内容");
                callback.onSuccess(answer);
            } catch (Exception error) {
                String message = error.getMessage();
                callback.onError(message == null || message.trim().isEmpty() ? "图片问答请求失败" : message);
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static String readAll(InputStream input) throws Exception {
        if (input == null) return "";
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }
}
