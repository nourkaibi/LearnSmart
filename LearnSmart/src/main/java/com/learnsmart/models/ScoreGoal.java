package com.learnsmart.models;

/** Reach a quiz percentage in a course. Progress is the best score of the course's quizzes. */
public class ScoreGoal extends LearningGoal {
    private static final long serialVersionUID = 2L;

    public ScoreGoal(String description, Course course, double targetPercent) {
        super(description, course, targetPercent);
    }

    @Override
    protected void checkTarget(double target) {
        if (!Double.isFinite(target) || target <= 0 || target > 100)
            throw new IllegalArgumentException("Target score must be greater than 0 and at most 100.");
    }

    @Override
    public double measure(StudentProgress progress) {
        return progress.getAttempts().stream()
                .filter(a -> getCourse().hasQuiz(a.getQuiz()))
                .mapToDouble(QuizAttempt::getPercentage).max().orElse(0);
    }

    @Override
    public String getUnit() { return "%"; }

    @Override
    public String getKind() { return "Quiz score"; }
}
