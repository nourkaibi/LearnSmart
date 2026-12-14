package com.learnsmart.ai;

import com.learnsmart.ai.http.HttpTransport;
import com.learnsmart.ai.http.Json;
import java.net.URI;
import java.util.Map;

/**
 * Any provider with an OpenAI-style /chat/completions endpoint: OpenAI, Groq
 * (free tier), OpenRouter, or a local Ollama server (no key, no internet).
 */
public class OpenAICompatibleAIService extends HttpAIService {
    public static final String DEFAULT_BASE_URL = "https://api.groq.com/openai/v1";
    public static final String DEFAULT_MODEL = "openai/gpt-oss-20b";

    private final String baseUrl;

    public OpenAICompatibleAIService(HttpTransport transport, String apiKey, String model,
                                     String baseUrl) {
        super(transport, apiKey, model);
        String url = baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://"))
            throw new IllegalArgumentException("The base URL must start with http:// or https://.");
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    @Override
    protected String providerName() {
        return baseUrl.contains("groq") ? "Groq" : baseUrl.contains("openai.com") ? "OpenAI"
                : isLocal() ? "Local model" : "OpenAI-compatible";
    }

    /** A local server such as Ollama does not need a key. */
    @Override
    protected boolean needsKey() { return !isLocal(); }

    private boolean isLocal() {
        return baseUrl.contains("://localhost") || baseUrl.contains("://127.0.0.1");
    }

    @Override
    protected URI endpoint() { return URI.create(baseUrl + "/chat/completions"); }

    @Override
    protected Map<String, String> headers() {
        return getApiKey().isEmpty() ? Map.of() : Map.of("Authorization", "Bearer " + getApiKey());
    }

    @Override
    protected String requestBody(String prompt) {
        return "{\"model\":" + Json.quote(getModel())
                + ",\"messages\":[{\"role\":\"user\",\"content\":" + Json.quote(prompt) + "}]}";
    }

    @Override
    protected String extractText(Object json) {
        Object content = Json.path(json, "choices", 0, "message", "content");
        return content instanceof String text ? text : null;
    }
}
