package com.learnsmart.strategies;

import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudentProgress;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Suggests the unfinished goal that is closest to completion, and the topic of
 * its course that the student misses most often.
 */
public class GoalBasedStrategy implements RecommendationStrategy {
    @Override
    public Recommendation recommend(Student student) {
        StudentProgress progress = student.getProgress();
        if (progress.getGoals().isEmpty())
            return Recommendation.message("Set a learning goal",
                    "A goal gives your study sessions a clear target.");
        Optional<LearningGoal> next = progress.getGoals().stream()
                .filter(g -> !g.isCompleted(progress))
                .max(Comparator.comparingDouble(g -> g.percentComplete(progress)));
        if (next.isEmpty())
            return Recommendation.message("All goals completed", "Set a more ambitious target.");

        LearningGoal goal = next.get();
        Course course = goal.getCourse();
        String topic = weakestTopic(student, course)
                .orElse(course.getTopics().isEmpty() ? null : course.getTopics().get(0));
        List<LearningResource> resources = topic == null ? List.of()
                : course.findResourcesByTopic(topic);
        if (resources.isEmpty()) resources = course.getResources().stream().limit(3).toList();
        return new Recommendation(
                "Finish the goal: " + goal.getDescription(),
                String.format(Locale.ROOT, "%.0f%% done: %s left to reach %s.%s",
                        goal.percentComplete(progress), goal.format(goal.remaining(progress)),
                        goal.format(goal.getTarget()),
                        topic == null ? "" : " Focus on " + topic + "."),
                course, topic, resources);
    }

    /** The topic with the most wrong answers in the latest attempts of the course's quizzes. */
    static Optional<String> weakestTopic(Student student, Course course) {
        Map<String, Integer> misses = new LinkedHashMap<>();
        course.getQuizzes().forEach(quiz -> student.getProgress().latestAttempt(quiz)
                .map(QuizAttempt::getMistakes).orElse(List.of())
                .forEach(m -> misses.merge(m.question().getTopic(), 1, Integer::sum)));
        return misses.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }
}
