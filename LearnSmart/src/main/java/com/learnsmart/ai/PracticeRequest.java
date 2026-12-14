package com.learnsmart.ai;

import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import java.util.List;

/**
 * What to generate practice questions about.
 *
 * @param library all the student's notes; the AI uses the ones about the topic
 *                as context and (for the simulated AI) the others as wrong options
 */
public record PracticeRequest(String topic, Difficulty difficulty, int count,
                              List<LearningResource> library, List<LearningResource> sources) {
    public static final int MAX_QUESTIONS = 10;

    /** Questions about a topic, found in the library by its name. */
    public PracticeRequest(String topic, Difficulty difficulty, int count, List<LearningResource> library) {
        this(topic, difficulty, count, library, List.of());
    }

    public PracticeRequest {
        if (topic == null || topic.isBlank())
            throw new IllegalArgumentException("Please provide a topic.");
        if (difficulty == null) throw new IllegalArgumentException("Please choose a difficulty.");
        if (count < 1 || count > MAX_QUESTIONS)
            throw new IllegalArgumentException("Ask for 1 to " + MAX_QUESTIONS + " questions.");
        topic = topic.trim();
        library = library == null ? List.of() : List.copyOf(library);
        sources = sources == null ? List.of() : List.copyOf(sources);
    }

    /**
     * The notes the questions are about: the chosen sources (for example one
     * lecture or one part), or else the notes whose topic or title matches.
     */
    public List<LearningResource> topicNotes() {
        if (!sources.isEmpty()) return sources;
        return library.stream().filter(this::isAboutTopic).toList();
    }

    /** All the other notes. */
    public List<LearningResource> otherNotes() {
        List<LearningResource> chosen = topicNotes();
        return library.stream().filter(r -> !chosen.contains(r)).toList();
    }

    private boolean isAboutTopic(LearningResource r) {
        return r.getTopic().equalsIgnoreCase(topic) || r.getTitle().equalsIgnoreCase(topic)
                || r.getTopic().toLowerCase().contains(topic.toLowerCase());
    }
}
