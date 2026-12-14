package com.learnsmart.strategies;

import com.learnsmart.models.Course;
import com.learnsmart.models.LearningResource;
import java.util.List;

/**
 * What to study next and why. course and practiceTopic are null when nothing
 * needs practice; otherwise a practice quiz can be generated for them.
 */
public record Recommendation(String headline, String reason, Course course, String practiceTopic,
                             List<LearningResource> resources) {
    public Recommendation {
        resources = List.copyOf(resources);
    }

    public static Recommendation message(String headline, String reason) {
        return new Recommendation(headline, reason, null, null, List.of());
    }

    public boolean hasPractice() { return course != null && practiceTopic != null; }
}
