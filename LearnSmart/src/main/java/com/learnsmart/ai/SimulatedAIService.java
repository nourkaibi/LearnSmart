package com.learnsmart.ai;

import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Offline, rule-based imitation of an AI provider. It calls no external API and
 * needs no key. Questions are built from the student's notes, so they can be marked.
 */
public class SimulatedAIService implements AIService {
    private final NoteQuestionBuilder builder;

    public SimulatedAIService() { this(new Random()); }

    /** A fixed Random makes the questions repeatable in tests. */
    public SimulatedAIService(Random random) { builder = new NoteQuestionBuilder(random); }

    @Override
    public String getName() { return "Simulated AI (no key needed)"; }

    @Override
    public List<Question> generateQuestions(PracticeRequest request) {
        // Harder levels use more multiple-choice questions.
        int choiceEvery = switch (request.difficulty()) {
            case BEGINNER -> 3;
            case INTERMEDIATE -> 2;
            case ADVANCED -> 1;
        };
        return builder.build(request, choiceEvery);
    }

    @Override
    public String summarizeResource(LearningResource resource) {
        if (resource == null) throw new IllegalArgumentException("Please choose a resource.");
        // Extractive summary: short notes keep their first two sentences; long
        // lectures keep a few sentences spread over the whole text.
        List<String> sentences = NoteQuestionBuilder.sentences(resource.getContent());
        String summary;
        if (sentences.isEmpty()) summary = resource.getContent();
        else if (sentences.size() <= 8)
            summary = String.join(" ", sentences.subList(0, Math.min(2, sentences.size())));
        else {
            StringBuilder points = new StringBuilder("Key points:");
            int step = sentences.size() / 6;
            for (int i = 0; i < 6; i++) points.append("\n- ").append(sentences.get(i * step));
            summary = points.toString();
        }
        return summary + "\nNext step: practise questions on " + resource.getTopic() + ".";
    }

    @Override
    public String answerQuestion(String question, List<LearningResource> notes) {
        if (question == null || question.isBlank())
            throw new IllegalArgumentException("Type a question first.");
        if (notes.isEmpty())
            return "I could not find anything about this in your notes. Add a note, or connect a"
                    + " real AI provider for general answers.";
        LearningResource best = notes.get(0);
        String sentence = NoteQuestionBuilder.sentences(best.getContent()).stream()
                .max(Comparator.comparingInt(s -> overlap(s, question)))
                .orElse(best.getContent());
        return sentence + "\n(From your note \"" + best.getTitle() + "\".)";
    }

    private static int overlap(String sentence, String question) {
        int score = 0;
        String lower = sentence.toLowerCase();
        for (String word : question.toLowerCase().split("\\W+"))
            if (word.length() > 3 && lower.contains(word)) score++;
        return score;
    }

    @Override
    public com.learnsmart.models.MindMapNode generateMindMap(String title, String content) {
        return MindMapOutline.fromText(title, content);
    }
}
