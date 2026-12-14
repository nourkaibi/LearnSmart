package com.learnsmart.ai;

/** The AI providers that can be chosen in the settings. */
public enum AIProvider {
    SIMULATED("Simulated AI (offline, no key)", "", "", ""),
    GEMINI("Google Gemini (free tier)", GeminiAIService.DEFAULT_MODEL, "GEMINI_API_KEY", ""),
    CLAUDE("Anthropic Claude", ClaudeAIService.DEFAULT_MODEL, "ANTHROPIC_API_KEY", ""),
    OPENAI_COMPATIBLE("Groq / OpenAI / Ollama", OpenAICompatibleAIService.DEFAULT_MODEL,
            "GROQ_API_KEY", OpenAICompatibleAIService.DEFAULT_BASE_URL);

    private final String label;
    private final String defaultModel;
    private final String keyVariable;
    private final String defaultBaseUrl;

    AIProvider(String label, String defaultModel, String keyVariable, String defaultBaseUrl) {
        this.label = label;
        this.defaultModel = defaultModel;
        this.keyVariable = keyVariable;
        this.defaultBaseUrl = defaultBaseUrl;
    }

    public String defaultModel() { return defaultModel; }

    /** Model names offered in the settings (any other name can be typed). */
    public java.util.List<String> suggestedModels() {
        return switch (this) {
            case SIMULATED -> java.util.List.of();
            case GEMINI -> java.util.List.of("gemini-3.5-flash-lite", "gemini-3.6-flash", "gemini-3.8-flash");
            case CLAUDE -> java.util.List.of(ClaudeAIService.DEFAULT_MODEL, "claude-sonnet-5-5");
            case OPENAI_COMPATIBLE -> java.util.List.of(OpenAICompatibleAIService.DEFAULT_MODEL,
                    "openai/gpt-oss-120b", "llama3.2");
        };
    }

    /** The environment variable that may hold the key, or "" if no key is needed. */
    public String keyVariable() { return keyVariable; }

    public String defaultBaseUrl() { return defaultBaseUrl; }

    public boolean usesBaseUrl() { return this == OPENAI_COMPATIBLE; }

    public boolean isReal() { return this != SIMULATED; }

    @Override
    public String toString() { return label; }
}
