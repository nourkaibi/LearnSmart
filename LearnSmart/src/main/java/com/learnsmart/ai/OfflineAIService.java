package com.learnsmart.ai;

import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import java.util.List;
import java.util.Random;

/**
 * Fixed sample responses that always work. Used as the fallback when the
 * chosen provider is unavailable.
 */
public class OfflineAIService implements AIService {
    private final NoteQuestionBuilder builder = new NoteQuestionBuilder(new Random(7));

    @Override
    public String getName() { return "Offline sample responses"; }

    /** True/false questions only, from the notes about the topic and from other notes. */
    @Override
    public List<Question> generateQuestions(PracticeRequest request) {
        return builder.build(request, 0);
    }

    @Override
    public String summarizeResource(LearningResource resource) {
        if (resource == null) throw new IllegalArgumentException("Please choose a resource.");
        return "STUDY GUIDE for \"" + resource.getTitle() + "\"\n"
                + "1. Read the resource and write its main idea in one sentence.\n"
                + "2. Note the key terms and one example.\n"
                + "3. Test yourself on " + resource.getTopic() + ".";
    }

    @Override
    public String answerQuestion(String question, List<LearningResource> notes) {
        if (notes.isEmpty()) return "No AI is available and nothing in your notes matches.";
        StringBuilder text = new StringBuilder("Your notes that match best:\n");
        for (LearningResource note : notes)
            text.append("\n").append(note.getTitle()).append("\n").append(note.getContent()).append("\n");
        return text.toString();
    }

    @Override
    public com.learnsmart.models.MindMapNode generateMindMap(String title, String content) {
        return MindMapOutline.fromText(title, content);
    }
}
