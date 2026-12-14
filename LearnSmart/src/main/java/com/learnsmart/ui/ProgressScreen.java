package com.learnsmart.ui;

import com.learnsmart.app.AppContext;
import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.ScoreGoal;
import com.learnsmart.models.StudyTimeGoal;
import com.learnsmart.models.StudySession;
import java.util.Locale;

/** Dashboard, learning goals and study sessions. */
public class ProgressScreen extends Screen {

    private final com.learnsmart.services.Achievements achievements = new com.learnsmart.services.Achievements();

    public ProgressScreen(Console console, AppContext context) { super(console, context); }

    @Override
    public void show() {
        int choice;
        while ((choice = console.menu("PROGRESS AND GOALS", "Back", "Dashboard", "Add a goal",
                "Edit a goal", "Delete a goal", "Record a study session",
                "Delete a study session", "History", "Review flashcards", "Set an exam date",
                "Revision plan for an exam", "Badges")) != 0) {
            switch (choice) {
                case 1 -> showDashboard();
                case 2 -> attempt(this::addGoal);
                case 3 -> attempt(this::editGoal);
                case 4 -> deleteGoal();
                case 5 -> attempt(this::recordSession);
                case 6 -> deleteSession();
                case 7 -> console.print("\n" + TextReports.history(context));
                case 8 -> reviewFlashcards();
                case 9 -> attempt(this::setExamDate);
                case 10 -> revisionPlan();
                case 11 -> achievements.badges(student(), java.time.LocalDate.now()).forEach(b ->
                        console.print((b.earned() ? "[x] " : "[ ] ") + b.name() + " - " + b.description()));
                default -> { }
            }
        }
    }

    public void showDashboard() {
        console.title("DASHBOARD - " + student().getName());
        console.print(TextReports.studySummary(context));
        console.print("Study streak: " + achievements.streak(student(), java.time.LocalDate.now()) + " day(s)"
                + " | Flashcards due: " + student().getFlashcards().due(java.time.LocalDate.now()).size());
        console.print("\nCourse        Study   Quiz score");
        for (Course course : student().getCourses()) {
            console.print(String.format(Locale.ROOT, "%-12s %4d min   %s", course.getCode(),
                    context.tracker().studyMinutes(student(), course),
                    TextReports.courseScore(context, course)));
        }
        console.print("\nGOALS");
        if (student().getProgress().getGoals().isEmpty()) console.print("No goals yet.");
        student().getProgress().getGoals()
                .forEach(g -> console.print(TextReports.goalLine(context, g)));
    }

    private void addGoal() {
        Course course = chooseCourse("GOAL FOR WHICH COURSE?");
        if (course == null) return;
        int kind = console.readInt("1 = reach a quiz score, 2 = study for a number of minutes: ", 1, 2);
        String description = console.readText("Goal description: ");
        LearningGoal goal = kind == 1
                ? new ScoreGoal(description, course, console.readInt("Target percentage (1-100): ", 1, 100))
                : new StudyTimeGoal(description, course, console.readInt(
                        "Target minutes (1-" + StudyTimeGoal.MAX_MINUTES + "): ", 1, StudyTimeGoal.MAX_MINUTES));
        if (!student().addLearningGoal(goal))
            throw new IllegalArgumentException("A goal with that description already exists.");
        saveChanges();
        console.print("Goal added.");
    }

    private void editGoal() {
        LearningGoal goal = console.choose("EDIT WHICH GOAL?", student().getProgress().getGoals());
        if (goal == null) return;
        String description = console.readOrKeep("Description", goal.getDescription());
        String target = console.readOrKeep("Target (" + goal.getUnit() + ")",
                String.format(Locale.ROOT, "%.0f", goal.getTarget()));
        double value;
        try {
            value = Double.parseDouble(target);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("The target must be a number.");
        }
        student().editGoal(goal, description, value);
        saveChanges();
        console.print(TextReports.goalLine(context, goal));
    }

    private void deleteGoal() {
        LearningGoal goal = console.choose("DELETE WHICH GOAL?", student().getProgress().getGoals());
        if (goal == null || !console.confirm("Delete \"" + goal.getDescription() + "\"?")) return;
        student().removeGoal(goal);
        saveChanges();
        console.print("Goal deleted.");
    }

    private void recordSession() {
        Course course = chooseCourse("COURSE STUDIED");
        if (course == null) return;
        String topic = console.readText("Topic: ");
        int minutes = console.readInt("Minutes (1-1440): ", 1, 1440);
        var date = console.readPastDate("Date YYYY-MM-DD (Enter = today): ");
        student().addStudySession(new StudySession(date, minutes, course, topic));
        saveChanges();
        console.print("Session saved.");
    }

    private void deleteSession() {
        StudySession session = console.choose("DELETE WHICH SESSION?", student().getProgress().getSessions());
        if (session == null || !console.confirm("Delete this session?")) return;
        student().removeStudySession(session);
        saveChanges();
        console.print("Session deleted.");
    }

    private void reviewFlashcards() {
        var due = student().getFlashcards().due(java.time.LocalDate.now());
        if (due.isEmpty()) {
            console.print("No flashcards are due today.");
            return;
        }
        int known = 0;
        for (var card : due) {
            console.print("\n" + card.getCourse().getCode() + " - " + card.getFront());
            console.readLine("Press Enter to see the answer...");
            console.print(card.getBack());
            boolean knew = console.confirm("Did you know it?");
            card.review(knew, java.time.LocalDate.now());
            if (knew) known++;
        }
        saveChanges();
        console.print("You knew " + known + " of " + due.size() + " cards.");
    }

    private void setExamDate() {
        Course course = chooseCourse("EXAM DATE FOR");
        if (course == null) return;
        String text = console.readLine("Exam date YYYY-MM-DD (empty = none): ");
        try {
            course.setExamDate(text.isBlank() ? null : java.time.LocalDate.parse(text));
            saveChanges();
            console.print("Saved.");
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Use the format YYYY-MM-DD.");
        }
    }

    private void revisionPlan() {
        Course course = chooseCourse("REVISION PLAN FOR");
        if (course == null) return;
        var days = new com.learnsmart.services.ExamPlanner().plan(student(), course, java.time.LocalDate.now());
        if (days.isEmpty()) console.print("Set a future exam date for this course first.");
        days.forEach(d -> {
            console.print(d.date().toString());
            d.tasks().forEach(t -> console.print("  - " + t));
        });
    }
}
