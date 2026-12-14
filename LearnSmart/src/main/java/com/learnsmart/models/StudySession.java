package com.learnsmart.models;

import java.io.Serializable;
import java.time.LocalDate;

/** Time spent studying a topic of one course. */
public class StudySession implements Serializable {
    private static final long serialVersionUID = 2L;

    private final LocalDate date;
    private final int durationMinutes;
    private final Course course;
    private final String topic;
    /** What the student wanted to achieve in this session, or null. */
    private final String goal;
    /** Whether the goal was reached: null until the student says so. */
    private Boolean goalReached;

    public StudySession(LocalDate date, int durationMinutes, Course course, String topic) {
        this(date, durationMinutes, course, topic, null);
    }

    /** A session with a goal, such as "finish lecture 3". */
    public StudySession(LocalDate date, int durationMinutes, Course course, String topic, String goal) {
        if (date == null || date.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Study date must be today or earlier.");
        if (durationMinutes <= 0 || durationMinutes > 1440)
            throw new IllegalArgumentException("Duration must be between 1 and 1440 minutes.");
        this.date = date;
        this.durationMinutes = durationMinutes;
        this.course = Validate.required(course, "Course");
        this.topic = Validate.text(topic, "Topic");
        this.goal = goal == null || goal.isBlank() ? null : goal.trim();
    }

    public LocalDate getDate() { return date; }
    public int getDurationMinutes() { return durationMinutes; }
    public Course getCourse() { return course; }
    public String getTopic() { return topic; }
    public java.util.Optional<String> getGoal() { return java.util.Optional.ofNullable(goal); }
    public java.util.Optional<Boolean> getGoalReached() { return java.util.Optional.ofNullable(goalReached); }

    /** Records at the end of the session whether its goal was reached. */
    public void setGoalReached(boolean reached) {
        if (goal == null) throw new IllegalStateException("This session has no goal.");
        this.goalReached = reached;
    }

    @Override
    public String toString() {
        String result = goal == null ? "" : " | goal: " + goal
                + (goalReached == null ? "" : goalReached ? " (reached)" : " (not reached)");
        return String.format("%s | %s | %s | %d min%s", date, course.getCode(), topic, durationMinutes, result);
    }
}
