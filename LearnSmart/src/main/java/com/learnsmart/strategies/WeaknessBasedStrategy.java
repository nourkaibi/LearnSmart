package com.learnsmart.strategies;

import com.learnsmart.models.Course;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Looks at the latest attempt of every quiz, picks the lowest score below the
 * pass mark and recommends resources for the topics that were missed.
 */
public class WeaknessBasedStrategy implements RecommendationStrategy {
    public static final double PASS_MARK = 70.0;

    @Override
    public Recommendation recommend(Student student) {
        Course weakestCourse = null;
        QuizAttempt weakest = null;
        boolean hasAttempts = false;
        for (Course course : student.getCourses()) {
            for (Quiz quiz : course.getQuizzes()) {
                var latest = student.getProgress().latestAttempt(quiz);
                if (latest.isEmpty()) continue;
                hasAttempts = true;
                QuizAttempt attempt = latest.get();
                if (attempt.getPercentage() < PASS_MARK
                        && (weakest == null || attempt.getPercentage() < weakest.getPercentage())) {
                    weakest = attempt;
                    weakestCourse = course;
                }
            }
        }
        if (!hasAttempts)
            return Recommendation.message("Take a first quiz",
                    "No quiz results yet, so weak topics cannot be identified.");
        if (weakest == null)
            return Recommendation.message("No weak course detected", String.format(Locale.ROOT,
                    "All your latest quiz scores are at least %.0f%%. Try a quiz you have not taken.",
                    PASS_MARK));

        List<String> topics = weakest.getWeakTopics();
        List<LearningResource> resources = new ArrayList<>();
        for (String topic : topics) resources.addAll(weakestCourse.findResourcesByTopic(topic));
        return new Recommendation(
                "Review " + weakestCourse.getCode() + " - " + weakestCourse.getName(),
                String.format(Locale.ROOT, "Latest score on \"%s\": %.0f%%. Topics missed: %s.",
                        weakest.getQuiz().getTitle(), weakest.getPercentage(), String.join(", ", topics)),
                weakestCourse, topics.get(0), resources.stream().limit(3).toList());
    }
}
