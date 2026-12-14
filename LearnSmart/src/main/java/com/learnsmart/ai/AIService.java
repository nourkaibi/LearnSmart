package com.learnsmart.ai;

import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import java.util.List;

/**
 * What LearnSmart needs from any AI provider. Every method may throw
 * {@link AIUnavailableException} when the provider cannot answer.
 */
public interface AIService {
    /** A short name shown in the interface, such as "Google Gemini (gemini-3.8-flash)". */
    String getName();

    /** Practice questions that can be put in a quiz and marked automatically. */
    List<Question> generateQuestions(PracticeRequest request);

    /** A short summary of a resource. */
    String summarizeResource(LearningResource resource);

    /** Answers a study question, using the given notes as context. */
    String answerQuestion(String question, List<LearningResource> notes);

    /** A mind map (main idea, branches, details) of a text such as a lecture. */
    com.learnsmart.models.MindMapNode generateMindMap(String title, String content);

    /** Receives progress messages such as retries. Services that never wait ignore it. */
    default void setStatusListener(java.util.function.Consumer<String> listener) { }
}
