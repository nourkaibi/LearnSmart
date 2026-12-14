package com.learnsmart.ai;

import java.util.Map;

/**
 * The chosen provider and its settings. The key is never written into the
 * source code: it comes from an environment variable or from the settings dialog.
 */
public record AIConfig(AIProvider provider, String apiKey, String model, String baseUrl) {

    public AIConfig {
        if (provider == null) provider = AIProvider.SIMULATED;
        apiKey = apiKey == null ? "" : apiKey.trim();
        model = model == null || model.isBlank() ? provider.defaultModel() : model.trim();
        baseUrl = baseUrl == null || baseUrl.isBlank() ? provider.defaultBaseUrl() : baseUrl.trim();
    }

    public static AIConfig simulated() { return new AIConfig(AIProvider.SIMULATED, "", "", ""); }

    /** The first real provider whose key variable is set, otherwise the simulated AI. */
    public static AIConfig fromEnvironment(Map<String, String> environment) {
        for (AIProvider provider : AIProvider.values()) {
            if (!provider.isReal()) continue;
            String key = environment.get(provider.keyVariable());
            if (key != null && !key.isBlank()) return new AIConfig(provider, key, "", "");
        }
        return simulated();
    }

    /** "set" or "not set", so the key itself is never displayed. */
    public String keyStatus() { return apiKey.isEmpty() ? "not set" : "set"; }
}
