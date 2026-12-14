package com.learnsmart.ai;

import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import java.util.List;
import java.util.function.Function;

/**
 * Decorator that asks a primary provider and switches to a fallback when it is
 * unavailable. It is itself an AIService, so the rest of the application does
 * not notice.
 */
public class ResilientAIService implements AIService {
    private final AIService primary;
    private volatile AIService fallback;
    private volatile boolean usedFallback;
    private volatile String lastProblem;

    public ResilientAIService(AIService primary, AIService fallback) {
        if (primary == null || fallback == null)
            throw new IllegalArgumentException("Both AI services are required.");
        this.primary = primary;
        this.fallback = fallback;
    }

    /** Replaces the service used when the primary is unavailable. */
    public void setFallback(AIService fallback) {
        if (fallback == null) throw new IllegalArgumentException("A fallback is required.");
        this.fallback = fallback;
    }

    /** The name of the service that answers when the primary cannot. */
    public String getFallbackName() { return fallback.getName(); }

    /** True if the most recent request was answered by the fallback. */
    public boolean usedFallback() { return usedFallback; }

    /** Why the primary failed the last time it failed, or null. */
    public String getLastProblem() { return lastProblem; }

    @Override
    public String getName() { return primary.getName(); }

    @Override
    public List<Question> generateQuestions(PracticeRequest request) {
        return call(service -> service.generateQuestions(request));
    }

    @Override
    public String summarizeResource(LearningResource resource) {
        return call(service -> service.summarizeResource(resource));
    }

    @Override
    public String answerQuestion(String question, List<LearningResource> notes) {
        return call(service -> service.answerQuestion(question, notes));
    }

    @Override
    public com.learnsmart.models.MindMapNode generateMindMap(String title, String content) {
        return call(service -> service.generateMindMap(title, content));
    }

    private <T> T call(Function<AIService, T> request) {
        try {
            T result = request.apply(primary);
            usedFallback = false;
            return result;
        } catch (AIUnavailableException ex) {
            usedFallback = true;
            lastProblem = ex.getMessage();
            return request.apply(fallback);
        }
    }
}
