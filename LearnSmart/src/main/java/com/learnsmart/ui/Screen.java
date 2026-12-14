package com.learnsmart.ui;

import com.learnsmart.app.AppContext;
import com.learnsmart.models.Course;
import com.learnsmart.models.Student;

/** Base class of the console screens: shared access to the console and the data. */
abstract class Screen {
    protected final Console console;
    protected final AppContext context;

    protected Screen(Console console, AppContext context) {
        this.console = console;
        this.context = context;
    }

    /** Shows the screen's menu until the user goes back. */
    public abstract void show();

    protected Student student() { return context.student(); }

    /** Saves after a change and warns if it did not work. */
    protected void saveChanges() {
        if (!context.save()) console.print("Warning: " + context.saveProblem());
    }

    protected Course chooseCourse(String title) {
        return console.choose(title, student().getCourses());
    }

    /** Runs an action and prints the message of a validation error instead of crashing. */
    protected void attempt(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            console.print("Not done: " + ex.getMessage());
        }
    }
}
