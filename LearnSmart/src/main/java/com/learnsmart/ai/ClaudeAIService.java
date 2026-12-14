package com.learnsmart.ai;

import com.learnsmart.ai.http.HttpTransport;
import com.learnsmart.ai.http.Json;
import java.net.URI;
import java.util.Map;

/** Anthropic Claude through the Messages API. */
public class ClaudeAIService extends HttpAIService {
    public static final String DEFAULT_MODEL = "claude-haiku-5-5";
    private static final int MAX_TOKENS = 1500;

    public ClaudeAIService(HttpTransport transport, String apiKey, String model) {
        super(transport, apiKey, model);
    }

    @Override
    protected String providerName() { return "Anthropic Claude"; }

    @Override
    protected URI endpoint() { return URI.create("https://api.anthropic.com/v1/messages"); }

    @Override
    protected Map<String, String> headers() {
        return Map.of("x-api-key", getApiKey(), "anthropic-version", "2023-06-01");
    }

    @Override
    protected String requestBody(String prompt) {
        return "{\"model\":" + Json.quote(getModel()) + ",\"max_tokens\":" + MAX_TOKENS
                + ",\"messages\":[{\"role\":\"user\",\"content\":" + Json.quote(prompt) + "}]}";
    }

    @Override
    protected String extractText(Object json) {
        return joinTexts(Json.path(json, "content"));
    }
}
