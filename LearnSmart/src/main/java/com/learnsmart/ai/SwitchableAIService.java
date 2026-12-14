package com.learnsmart.ai;

import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import java.util.List;

/**
 * Decorator that holds the chosen provider and can switch it off to
 * demonstrate an outage. Works the same for the simulated and the real providers.
 */
public class SwitchableAIService implements AIService {
    private volatile AIService provider;
    private volatile boolean online = true;

    public SwitchableAIService(AIService provider) { setProvider(provider); }

    public AIService getProvider() { return provider; }

    public void setProvider(AIService provider) {
        if (provider == null) throw new IllegalArgumentException("A provider is required.");
        this.provider = provider;
    }

    public boolean isOnline() { return online; }

    public void setOnline(boolean online) { this.online = online; }

    @Override
    public String getName() { return provider.getName(); }

    @Override
    public List<Question> generateQuestions(PracticeRequest request) {
        return active().generateQuestions(request);
    }

    @Override
    public String summarizeResource(LearningResource resource) {
        return active().summarizeResource(resource);
    }

    @Override
    public String answerQuestion(String question, List<LearningResource> notes) {
        return active().answerQuestion(question, notes);
    }

    @Override
    public com.learnsmart.models.MindMapNode generateMindMap(String title, String content) {
        return active().generateMindMap(title, content);
    }

    private AIService active() {
        if (!online) throw new AIUnavailableException("The AI service is switched off (outage demo).");
        return provider;
    }
}
