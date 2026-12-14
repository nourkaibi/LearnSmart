package com.learnsmart.gui;

import com.learnsmart.app.AppContext;
import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;

/** What the pages may ask of the main window. */
interface Shell {
    AppContext context();

    /** Saves after a change and updates the status in the sidebar. */
    void changed();

    /** Opens the quiz page and starts this quiz. */
    void takeQuiz(Course course, Quiz quiz);

    /** Opens the quiz page with this quiz selected for editing. */
    void showQuiz(Course course, Quiz quiz);

    /** Pip the penguin, shared by all pages. */
    Companion companion();

    /** Pip walks across the window, saying a line (or a random one if null). */
    void stroll(String line);

    /** Shows the running study timer in the sidebar ("Focus 42:10"), or hides it (null). */
    void timerStatus(String text);
}
