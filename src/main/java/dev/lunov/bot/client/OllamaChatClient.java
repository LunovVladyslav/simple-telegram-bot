package dev.lunov.bot.client;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class OllamaChatClient {
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.MINUTES)
            .readTimeout(2, TimeUnit.MINUTES)
            .writeTimeout(2, TimeUnit.MINUTES)
            .build();

    public String ask(String prompt) throws IOException {
        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");

        String requestBody = new JSONObject()
                .put("model", "mistral")
                .put("prompt", prompt)
                .put("stream", false)
                .toString();

        Request request = new Request.Builder()
                .url("http://192.168.100.6:11434/api/generate")
                .post(okhttp3.RequestBody.create(requestBody, mediaType))
                .addHeader("Content-Type", "application/json")
                .build();

        try (var response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code " + response);
            }
            if (response.body() == null) {
                return "AI service returned empty response";
            }
            String responseBody = response.body().string();
            JSONObject jsonResponse = new JSONObject(responseBody);

            return jsonResponse.getString("response");
        }
    }
}
