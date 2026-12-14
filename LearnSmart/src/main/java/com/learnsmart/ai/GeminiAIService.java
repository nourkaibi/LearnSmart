package com.learnsmart.ai;

import com.learnsmart.ai.http.HttpTransport;
import com.learnsmart.ai.http.Json;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Google Gemini through the generateContent REST endpoint. Has a free tier. */
public class GeminiAIService extends HttpAIService {
    /** Flash-Lite: lighter and faster, and its free tier allows more requests than Flash. */
    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";

    public GeminiAIService(HttpTransport transport, String apiKey, String model) {
        super(transport, apiKey, model);
    }

    @Override
    protected String providerName() { return "Google Gemini"; }

    @Override
    protected URI endpoint() {
        return URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                + URLEncoder.encode(getModel(), StandardCharsets.UTF_8) + ":generateContent");
    }

    @Override
    protected Map<String, String> headers() { return Map.of("x-goog-api-key", getApiKey()); }

    @Override
    protected String requestBody(String prompt) {
        return "{\"contents\":[{\"parts\":[{\"text\":" + Json.quote(prompt) + "}]}]}";
    }

    @Override
    protected String extractText(Object json) {
        return joinTexts(Json.path(json, "candidates", 0, "content", "parts"));
    }
}
