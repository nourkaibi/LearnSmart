package com.learnsmart.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Everything a student has achieved so far: goals, study sessions and quiz attempts. */
public class StudentProgress implements Serializable {
    private static final long serialVersionUID = 2L;

    private final List<LearningGoal> goals = new ArrayList<>();
    private final List<StudySession> sessions = new ArrayList<>();
    private final List<QuizAttempt> attempts = new ArrayList<>();

    public List<LearningGoal> getGoals() { return Collections.unmodifiableList(goals); }
    public List<StudySession> getSessions() { return Collections.unmodifiableList(sessions); }
    public List<QuizAttempt> getAttempts() { return Collections.unmodifiableList(attempts); }

    /** The most recently recorded attempt for a quiz. */
    public Optional<QuizAttempt> latestAttempt(Quiz quiz) {
        for (int i = attempts.size() - 1; i >= 0; i--)
            if (attempts.get(i).getQuiz() == quiz) return Optional.of(attempts.get(i));
        return Optional.empty();
    }

    // Package-private: only Student may change progress, after checking enrolment.
    void add(LearningGoal goal) { goals.add(goal); }
    void add(StudySession session) { sessions.add(session); }
    void add(QuizAttempt attempt) { attempts.add(attempt); }
    boolean remove(LearningGoal goal) { return goals.remove(goal); }
    boolean remove(StudySession session) { return sessions.remove(session); }

    /** Deletes everything that belongs to a course that is being removed. */
    void removeCourse(Course course) {
        goals.removeIf(g -> g.getCourse() == course);
        sessions.removeIf(s -> s.getCourse() == course);
        attempts.removeIf(a -> course.hasQuiz(a.getQuiz()));
    }

    void removeAttemptsOf(Quiz quiz) { attempts.removeIf(a -> a.getQuiz() == quiz); }
}
