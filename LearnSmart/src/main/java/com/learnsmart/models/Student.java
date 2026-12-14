package com.learnsmart.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A student, the courses they follow and their learning progress. All changes
 * that must keep several objects consistent go through this class.
 */
public class Student implements Serializable {
    private static final long serialVersionUID = 2L;
    private static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final int studentId;
    private final String name;
    private final String email;
    private final List<Course> courses = new ArrayList<>();
    private final StudentProgress progress = new StudentProgress();
    /** Where the student is in a school programme, if they chose one (may be null). */
    private com.learnsmart.catalog.ProgrammeChoice programmeChoice;
    /** Not final: profiles saved by an older version have no deck yet. */
    private FlashcardDeck flashcards = new FlashcardDeck();

    public Student(int studentId, String name, String email) {
        this.studentId = Validate.positive(studentId, "Student ID");
        this.name = Validate.text(name, "Name");
        if (email == null || !email.trim().matches(EMAIL))
            throw new IllegalArgumentException("Enter a valid email address.");
        this.email = email.trim();
    }

    public int getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public List<Course> getCourses() { return Collections.unmodifiableList(courses); }
    public StudentProgress getProgress() { return progress; }

    public FlashcardDeck getFlashcards() {
        if (flashcards == null) flashcards = new FlashcardDeck();
        return flashcards;
    }

    public java.util.Optional<com.learnsmart.catalog.ProgrammeChoice> getProgrammeChoice() {
        return java.util.Optional.ofNullable(programmeChoice);
    }

    public void setProgrammeChoice(com.learnsmart.catalog.ProgrammeChoice choice) {
        this.programmeChoice = choice;
    }

    // ---------- courses ----------

    public Optional<Course> findCourse(int courseId) {
        return courses.stream().filter(c -> c.getCourseId() == courseId).findFirst();
    }

    /** The smallest positive course ID that is not used yet. */
    public int nextCourseId() {
        int id = 1;
        while (findCourse(id).isPresent()) id++;
        return id;
    }

    /** One more than the highest resource ID in any followed course. */
    public int nextResourceId() {
        return courses.stream().flatMap(c -> c.getResources().stream())
                .mapToInt(LearningResource::getResourceId).max().orElse(0) + 1;
    }

    /** One more than the highest quiz ID in any followed course. */
    public int nextQuizId() {
        return courses.stream().flatMap(c -> c.getQuizzes().stream())
                .mapToInt(Quiz::getQuizId).max().orElse(0) + 1;
    }

    /** Adds a course unless its ID or its code is already used. */
    public boolean enrollInCourse(Course course) {
        if (course == null || findCourse(course.getCourseId()).isPresent()
                || codeTaken(course.getCode(), null)) return false;
        courses.add(course);
        return true;
    }

    /** Changes code, name and description. The code must stay unique. */
    public void editCourse(Course course, String code, String name, String description) {
        requireFollowed(course);
        if (code != null && codeTaken(code.trim(), course))
            throw new IllegalArgumentException("Another course already uses the code " + code.trim() + ".");
        course.update(code, name, description);
    }

    /** Removes a course together with its goals, study sessions and quiz results. */
    public boolean removeCourse(Course course) {
        if (!courses.remove(course)) return false;
        progress.removeCourse(course);
        getFlashcards().removeCourse(course);
        return true;
    }

    /** Deletes a quiz of a followed course and the attempts made on it. */
    public boolean removeQuiz(Course course, Quiz quiz) {
        requireFollowed(course);
        if (!course.removeQuiz(quiz)) return false;
        progress.removeAttemptsOf(quiz);
        return true;
    }

    /** The course that contains this quiz, if the student follows it. */
    public Optional<Course> courseOf(Quiz quiz) {
        return courses.stream().filter(c -> c.hasQuiz(quiz)).findFirst();
    }

    /** The course that contains this resource, if the student follows it. */
    public Optional<Course> courseOf(LearningResource resource) {
        return courses.stream().filter(c -> c.getResources().contains(resource)).findFirst();
    }

    private boolean codeTaken(String code, Course ignored) {
        return courses.stream().anyMatch(c -> c != ignored && c.getCode().equalsIgnoreCase(code));
    }

    private void requireFollowed(Course course) {
        if (course == null || !courses.contains(course))
            throw new IllegalArgumentException("The student does not follow this course.");
    }

    // ---------- goals ----------

    public boolean addLearningGoal(LearningGoal goal) {
        if (goal == null || !courses.contains(goal.getCourse())
                || descriptionTaken(goal.getDescription(), null)) return false;
        progress.add(goal);
        return true;
    }

    public void editGoal(LearningGoal goal, String description, double target) {
        if (goal == null || !progress.getGoals().contains(goal))
            throw new IllegalArgumentException("Unknown goal.");
        if (description != null && descriptionTaken(description.trim(), goal))
            throw new IllegalArgumentException("A goal with that description already exists.");
        goal.update(description, target);
    }

    public boolean removeGoal(LearningGoal goal) { return progress.remove(goal); }

    private boolean descriptionTaken(String description, LearningGoal ignored) {
        return progress.getGoals().stream().anyMatch(
                g -> g != ignored && g.getDescription().equalsIgnoreCase(description));
    }

    // ---------- sessions and attempts ----------

    public boolean addStudySession(StudySession session) {
        if (session == null || !courses.contains(session.getCourse())) return false;
        progress.add(session);
        return true;
    }

    public boolean removeStudySession(StudySession session) { return progress.remove(session); }

    /**
     * Stores a quiz result if the quiz belongs to a followed course, and turns
     * its wrong answers into flashcards.
     */
    public boolean recordAttempt(QuizAttempt attempt) {
        if (attempt == null) return false;
        Optional<Course> course = courseOf(attempt.getQuiz());
        if (course.isEmpty()) return false;
        progress.add(attempt);
        getFlashcards().addMistakes(attempt, course.get(), attempt.getDate());
        return true;
    }

    @Override
    public String toString() {
        return name + " <" + email + ">";
    }
}
