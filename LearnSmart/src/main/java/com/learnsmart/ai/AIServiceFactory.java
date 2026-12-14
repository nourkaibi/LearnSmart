package com.learnsmart.ai;

import com.learnsmart.ai.http.HttpTransport;
import com.learnsmart.ai.http.JdkHttpTransport;
import java.util.Random;
import java.util.function.Consumer;

/** The one place that turns settings into a provider. A new provider is added here. */
public class AIServiceFactory {
    private final HttpTransport transport;
    private volatile Consumer<String> statusListener = message -> { };

    public AIServiceFactory() { this(new JdkHttpTransport()); }

    public AIServiceFactory(HttpTransport transport) { this.transport = transport; }

    /** Where providers report progress, such as retries. Applies to providers already created. */
    public void setStatusListener(Consumer<String> listener) {
        this.statusListener = listener == null ? message -> { } : listener;
    }

    public AIService create(AIConfig config) {
        AIService service = build(config);
        service.setStatusListener(message -> statusListener.accept(message));
        return service;
    }

    private AIService build(AIConfig config) {
        return switch (config.provider()) {
            case SIMULATED -> new SimulatedAIService(new Random());
            case GEMINI -> new GeminiAIService(transport, config.apiKey(), config.model());
            case CLAUDE -> new ClaudeAIService(transport, config.apiKey(), config.model());
            case OPENAI_COMPATIBLE -> new OpenAICompatibleAIService(
                    transport, config.apiKey(), config.model(), config.baseUrl());
        };
    }
}
