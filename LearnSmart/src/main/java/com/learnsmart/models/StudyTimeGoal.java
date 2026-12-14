package com.learnsmart.models;

/** Study a course for a number of minutes. Progress is the total of its study sessions. */
public class StudyTimeGoal extends LearningGoal {
    private static final long serialVersionUID = 2L;
    public static final int MAX_MINUTES = 100_000;

    public StudyTimeGoal(String description, Course course, int targetMinutes) {
        super(description, course, targetMinutes);
    }

    @Override
    protected void checkTarget(double target) {
        if (target < 1 || target > MAX_MINUTES || target != Math.rint(target))
            throw new IllegalArgumentException(
                    "Target time must be a whole number of minutes between 1 and " + MAX_MINUTES + ".");
    }

    @Override
    public double measure(StudentProgress progress) {
        return progress.getSessions().stream()
                .filter(s -> s.getCourse() == getCourse())
                .mapToInt(StudySession::getDurationMinutes).sum();
    }

    @Override
    public String getUnit() { return "min"; }

    @Override
    public String getKind() { return "Study time"; }
}
