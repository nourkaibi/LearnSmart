package com.learnsmart.gui;

import com.learnsmart.coach.CoachMessage;
import com.learnsmart.coach.StudyCoach;
import com.learnsmart.models.Student;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What Pip is saying right now. The penguin panels observe it (Observer pattern),
 * so a message appears on every penguin at once.
 */
class Companion {
    private final StudyCoach coach = new StudyCoach();
    private final List<Consumer<CoachMessage>> listeners = new ArrayList<>();
    private CoachMessage current;
    private boolean quiet;
    private boolean walking = true;
    private int nextReminder;

    StudyCoach coach() { return coach; }

    CoachMessage current() { return current; }

    void addListener(Consumer<CoachMessage> listener) {
        listeners.add(listener);
        if (current != null) listener.accept(current);
    }

    void say(CoachMessage message) {
        current = message;
        listeners.forEach(l -> l.accept(message));
    }

    /** While focusing, reminders do not interrupt (reactions still do). */
    void setQuiet(boolean quiet) { this.quiet = quiet; }

    boolean isQuiet() { return quiet; }

    /** Whether Pip may walk across the window now and then. */
    boolean canWalk() { return walking; }

    void setWalking(boolean walking) { this.walking = walking; }

    /** Shows the next reminder, going through all of them in turn. */
    void remind(Student student) {
        if (quiet) return;
        List<CoachMessage> all = coach.reminders(student);
        say(all.get(nextReminder++ % all.size()));
    }
}
