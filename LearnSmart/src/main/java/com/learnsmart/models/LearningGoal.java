package com.learnsmart.models;

import java.io.Serializable;
import java.util.Locale;

/**
 * A measurable target for one course. Each subclass decides what is measured,
 * so the progress is always calculated from the recorded data and never goes stale.
 */
public abstract class LearningGoal implements Serializable {
    private static final long serialVersionUID = 2L;

    private String description;
    private final Course course;
    private double target;

    protected LearningGoal(String description, Course course, double target) {
        this.course = Validate.required(course, "Course");
        update(description, target);
    }

    public String getDescription() { return description; }
    public Course getCourse() { return course; }
    public double getTarget() { return target; }

    /** Package-private: Student.editGoal checks for duplicate descriptions first. */
    final void update(String description, double target) {
        String text = Validate.text(description, "Goal description");
        checkTarget(target);
        this.description = text;
        this.target = target;
    }

    /** Throws IllegalArgumentException if the target is not allowed for this kind of goal. */
    protected abstract void checkTarget(double target);

    /** The value reached so far, in the unit of the goal. */
    public abstract double measure(StudentProgress progress);

    /** "%" or "min". */
    public abstract String getUnit();

    /** A short name for the kind of goal, such as "Quiz score". */
    public abstract String getKind();

    /** How far the goal is reached, from 0 to 100. */
    public double percentComplete(StudentProgress progress) {
        return Math.min(100.0, 100.0 * measure(progress) / target);
    }

    public boolean isCompleted(StudentProgress progress) {
        return measure(progress) >= target - 1e-9;
    }

    /** Units still needed (never negative). */
    public double remaining(StudentProgress progress) {
        return Math.max(0, target - measure(progress));
    }

    /** An amount with its unit, such as "75%" or "90 min". */
    public String format(double amount) {
        String unit = getUnit();
        return String.format(Locale.ROOT, "%.0f", amount) + (unit.equals("%") ? "%" : " " + unit);
    }

    /** One line with the target, the value reached and the status. */
    public String describe(StudentProgress progress) {
        return String.format(Locale.ROOT, "%s [%s] | %s: %s of %s | %s",
                description, course.getCode(), getKind(), format(measure(progress)),
                format(target), isCompleted(progress) ? "COMPLETED" : "IN PROGRESS");
    }

    @Override
    public String toString() {
        return description + " [" + course.getCode() + "]";
    }
}
