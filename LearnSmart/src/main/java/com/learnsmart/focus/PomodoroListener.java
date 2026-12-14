package com.learnsmart.focus;

/** Told about everything the timer does, so the window and the data can follow. */
public interface PomodoroListener {
    /** Every second, and after every change of state. */
    default void changed(PomodoroTimer timer) { }

    /** A focus block ended (finished, or stopped after at least one minute). */
    default void focusDone(PomodoroTimer timer, int minutes, boolean finished) { }

    /** A break ended and the next focus block starts. */
    default void breakDone(PomodoroTimer timer) { }
}
