package com.learnsmart.services;

import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Student;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Answers a question by finding the student's notes that share the most words
 * with it. This is keyword search, not artificial intelligence.
 */
public class NoteSearch {
    private static final int MAX_RESULTS = 3;
    private static final Set<String> IGNORED = Set.of(
            "a", "an", "and", "are", "about", "be", "between", "can", "define", "do", "does",
            "explain", "for", "give", "how", "i", "in", "is", "it", "its", "me", "my", "of",
            "on", "or", "tell", "that", "the", "this", "to", "was", "what", "when", "where",
            "which", "who", "why", "with", "you");

    private record Match(LearningResource resource, int score) { }

    public List<LearningResource> search(Student student, String question) {
        Set<String> wanted = words(question);
        return student.getCourses().stream()
                .flatMap(c -> c.getResources().stream())
                .map(r -> new Match(r, score(r, wanted)))
                .filter(m -> m.score() > 0)
                .sorted(Comparator.comparingInt(Match::score).reversed())
                .limit(MAX_RESULTS)
                .map(Match::resource)
                .toList();
    }

    /** A word found in the title or topic counts more than one found in the text. */
    private static int score(LearningResource resource, Set<String> wanted) {
        Set<String> heading = words(resource.getTitle() + " " + resource.getTopic());
        Set<String> body = words(resource.getContent());
        int score = 0;
        for (String word : wanted) {
            if (heading.contains(word)) score += 3;
            if (body.contains(word)) score += 1;
        }
        return score;
    }

    private static Set<String> words(String text) {
        if (text == null) return Set.of();
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(w -> w.length() > 1 && !IGNORED.contains(w))
                // treat simple plurals like the singular
                .map(w -> w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w)
                .collect(Collectors.toSet());
    }
}
