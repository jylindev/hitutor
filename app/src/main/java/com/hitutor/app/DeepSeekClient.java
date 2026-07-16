package com.hitutor.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class DeepSeekClient {
    interface Callback {
        void onSuccess(String answer);
        void onError(String message);
    }

    private static final String ENDPOINT = "https://api.deepseek.com/chat/completions";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private DeepSeekClient() {}

    static boolean isConfigured() {
        return BuildConfig.DEEPSEEK_API_KEY != null && !BuildConfig.DEEPSEEK_API_KEY.trim().isEmpty();
    }

    static void ask(String question, String language, long videoPositionMs, Callback callback) {
        try {
            String answerLanguage = language.equals("en") ? "English" : language.equals("id") ? "Bahasa Indonesia" : "简体中文";
            long seconds = Math.max(0, videoPositionMs / 1000);
            String systemPrompt = "你是 HiTutor 中友善、耐心的儿童 AI 学习伙伴布迪。"
                + "学生正在观看勾股定理教学视频。用适合小学生理解的方式回答，先给简短结论，再用直观例子解释；"
                + "不要编造视频中不存在的内容。请使用" + answerLanguage + "回答，控制在 180 字以内。";
            String userPrompt = "视频播放到约 " + seconds + " 秒时，学生问：" + question;
            JSONArray messages = new JSONArray()
                .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                .put(new JSONObject().put("role", "user").put("content", userPrompt));
            JSONObject payload = new JSONObject()
                .put("model", "deepseek-v4-flash")
                .put("thinking", new JSONObject().put("type", "disabled"))
                .put("messages", messages)
                .put("max_tokens", 500)
                .put("stream", false);
            EXECUTOR.execute(() -> request(payload, callback));
        } catch (Exception error) {
            callback.onError("无法创建问答请求：" + error.getMessage());
        }
    }

    static void summarizeLearning(String historyJson, String mistakes, String language, Callback callback) {
        try {
            String answerLanguage = language.equals("en") ? "English" : language.equals("id") ? "Bahasa Indonesia" : "简体中文";
            String systemPrompt = "你是 HiTutor 的儿童学习分析师。根据近期提问、AI 回答和错题，判断学生表现；"
                + "只根据记录推断，不做医学或心理诊断。所有内容使用" + answerLanguage + "。"
                + "必须返回 JSON 对象，键固定为 summary、strengths、weaknesses、practice_questions。"
                + "strengths 和 weaknesses 是字符串数组，各 2 到 4 项；practice_questions 是对象数组，每项包含 question 和 hint，共 3 题。";
            String userPrompt = "近期问答记录：" + historyJson + "\n错题记录：" + (mistakes == null || mistakes.trim().isEmpty() ? "无" : mistakes);
            JSONArray messages = new JSONArray()
                .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                .put(new JSONObject().put("role", "user").put("content", userPrompt));
            JSONObject payload = new JSONObject()
                .put("model", "deepseek-v4-flash")
                .put("thinking", new JSONObject().put("type", "disabled"))
                .put("messages", messages)
                .put("response_format", new JSONObject().put("type", "json_object"))
                .put("max_tokens", 1_200)
                .put("stream", false);
            EXECUTOR.execute(() -> request(payload, callback));
        } catch (Exception error) {
            callback.onError("无法创建学习分析请求：" + error.getMessage());
        }
    }

    private static void request(JSONObject payload, Callback callback) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(60_000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + BuildConfig.DEEPSEEK_API_KEY);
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
                        apiMessage = new JSONObject(response).optJSONObject("error").optString("message", apiMessage);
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
            callback.onError(message == null || message.trim().isEmpty() ? "网络请求失败" : message);
        } finally {
            if (connection != null) connection.disconnect();
        }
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
