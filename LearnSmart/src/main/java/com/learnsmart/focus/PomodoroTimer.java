package com.learnsmart.focus;

import java.util.ArrayList;
import java.util.List;

/**
 * "Study with me" timer: focus blocks (50 minutes by default) and breaks
 * (10 minutes). It has no clock of its own: the window calls {@link #tick()}
 * every second, which also makes it easy to test.
 */
public class PomodoroTimer {
    private final List<PomodoroListener> listeners = new ArrayList<>();
    private PomodoroState state = new IdleState();
    private int focusMinutes = 50;
    private int breakMinutes = 10;
    private int remainingSeconds;
    private int elapsedFocusSeconds;
    private int roundsDone;

    public void addListener(PomodoroListener listener) { listeners.add(listener); }

    public String getStateLabel() { return state.label(); }
    public boolean isRunning() { return state.isRunning(); }
    public boolean isPaused() { return state instanceof PausedState; }
    public boolean isActive() { return !(state instanceof IdleState); }
    public boolean isFocus() { return state.isFocus(); }
    public int getRemainingSeconds() { return remainingSeconds; }
    public int getRoundsDone() { return roundsDone; }
    public int getFocusMinutes() { return focusMinutes; }
    public int getBreakMinutes() { return breakMinutes; }

    /** Fraction of the current block already done, from 0 to 1. */
    public double getProgress() {
        int total = (isFocus() ? focusMinutes : breakMinutes) * 60;
        return isActive() && total > 0 ? 1.0 - (double) remainingSeconds / total : 0;
    }

    /** "49:59". */
    public String getClock() {
        return String.format("%02d:%02d", remainingSeconds / 60, remainingSeconds % 60);
    }

    /** Starts a new run with the given lengths in minutes. */
    public void start(int focus, int pause) {
        if (focus < 1 || focus > 180) throw new IllegalArgumentException("Focus time must be 1 to 180 minutes.");
        if (pause < 1 || pause > 60) throw new IllegalArgumentException("Break time must be 1 to 60 minutes.");
        focusMinutes = focus;
        breakMinutes = pause;
        roundsDone = 0;
        beginFocus();
    }

    public void tick() { state.tick(this); notifyChanged(); }
    public void pause() { state.pause(this); notifyChanged(); }
    public void resume() { state.resume(this); notifyChanged(); }
    public void skip() { state.skip(this); notifyChanged(); }

    /** Ends the run. Focus time already done (at least one minute) still counts. */
    public void stop() {
        if (state.isFocus() && elapsedFocusSeconds >= 60) report(elapsedFocusSeconds / 60, false);
        elapsedFocusSeconds = 0;
        change(new IdleState());
        remainingSeconds = 0;
        notifyChanged();
    }

    // ---------- used by the states ----------

    void change(PomodoroState next) { state = next; }

    /** One second less; returns true when the block is over. */
    boolean countDown() {
        if (state.isFocus()) elapsedFocusSeconds++;
        remainingSeconds = Math.max(0, remainingSeconds - 1);
        return remainingSeconds == 0;
    }

    void finishFocus() {
        roundsDone++;
        report(focusMinutes, true);
        elapsedFocusSeconds = 0;
        state = new BreakState();
        remainingSeconds = breakMinutes * 60;
    }

    void finishFocusEarly() {
        if (elapsedFocusSeconds >= 60) report(elapsedFocusSeconds / 60, false);
        elapsedFocusSeconds = 0;
        state = new BreakState();
        remainingSeconds = breakMinutes * 60;
    }

    void finishBreak() {
        listeners.forEach(l -> l.breakDone(this));
        beginFocus();
    }

    private void beginFocus() {
        state = new FocusState();
        remainingSeconds = focusMinutes * 60;
        elapsedFocusSeconds = 0;
        notifyChanged();
    }

    private void report(int minutes, boolean finished) {
        listeners.forEach(l -> l.focusDone(this, minutes, finished));
    }

    private void notifyChanged() { listeners.forEach(l -> l.changed(this)); }
}
