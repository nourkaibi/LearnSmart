package com.learnsmart.services;

import com.learnsmart.models.Course;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudySession;
import java.util.Optional;
import java.util.OptionalDouble;

/** Calculates progress statistics. It performs no printing. */
public class ProgressTracker {
    public int totalStudyMinutes(Student student) {
        return student.getProgress().getSessions().stream()
                .mapToInt(StudySession::getDurationMinutes).sum();
    }

    public int studyMinutes(Student student, Course course) {
        return student.getProgress().getSessions().stream()
                .filter(s -> s.getCourse() == course)
                .mapToInt(StudySession::getDurationMinutes).sum();
    }

    /** Average completion of all goals, from 0 to 100. */
    public double averageGoalProgress(Student student) {
        var progress = student.getProgress();
        return progress.getGoals().stream()
                .mapToDouble(g -> g.percentComplete(progress)).average().orElse(0.0);
    }

    public int completedGoals(Student student) {
        var progress = student.getProgress();
        return (int) progress.getGoals().stream().filter(g -> g.isCompleted(progress)).count();
    }

    /** Average of the latest score of each quiz taken in the course. */
    public OptionalDouble courseScore(Student student, Course course) {
        return course.getQuizzes().stream()
                .map(q -> student.getProgress().latestAttempt(q))
                .flatMap(Optional::stream)
                .mapToDouble(QuizAttempt::getPercentage).average();
    }

    public int quizzesTaken(Student student, Course course) {
        return (int) course.getQuizzes().stream()
                .filter(q -> student.getProgress().latestAttempt(q).isPresent()).count();
    }
}
