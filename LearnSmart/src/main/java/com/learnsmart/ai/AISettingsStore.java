package com.learnsmart.ai;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Remembers the AI settings in a small properties file outside the project
 * folder (~/.learnsmart/ai.properties). The key is stored only if the user asks.
 */
public class AISettingsStore {
    private static final String OLD_GEMINI_DEFAULT = "gemini-3.8-flash";
    private final Path file;

    public AISettingsStore(Path file) { this.file = file; }

    public static AISettingsStore defaultLocation() {
        return new AISettingsStore(Path.of(System.getProperty("user.home"), ".learnsmart", "ai.properties"));
    }

    public Optional<AIConfig> load() {
        if (!Files.exists(file)) return Optional.empty();
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(in);
            AIProvider provider = AIProvider.valueOf(p.getProperty("provider", "SIMULATED"));
            String model = p.getProperty("model", "");
            // Settings saved with the old default move to the lighter model, which has a bigger free quota.
            if (provider == AIProvider.GEMINI && model.equals(OLD_GEMINI_DEFAULT)) model = "";
            return Optional.of(new AIConfig(provider, p.getProperty("key", ""), model, p.getProperty("baseUrl", "")));
        } catch (IOException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public void save(AIConfig config, boolean rememberKey) throws IOException {
        Properties p = new Properties();
        p.setProperty("provider", config.provider().name());
        p.setProperty("model", config.model());
        p.setProperty("baseUrl", config.baseUrl());
        if (rememberKey) p.setProperty("key", config.apiKey());
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            p.store(out, "LearnSmart AI settings");
        }
    }
}
