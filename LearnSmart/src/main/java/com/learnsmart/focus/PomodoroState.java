package com.learnsmart.focus;

/**
 * What the timer does in each situation (State pattern). The timer passes
 * every button and every second to its current state.
 */
abstract class PomodoroState {
    abstract String label();

    /** Called once per second. */
    void tick(PomodoroTimer timer) { }

    void pause(PomodoroTimer timer) { }

    void resume(PomodoroTimer timer) { }

    void skip(PomodoroTimer timer) { }

    boolean isRunning() { return false; }

    boolean isFocus() { return false; }
}

final class IdleState extends PomodoroState {
    @Override
    String label() { return "Ready"; }
}

final class FocusState extends PomodoroState {
    @Override
    String label() { return "Focus"; }

    @Override
    boolean isRunning() { return true; }

    @Override
    boolean isFocus() { return true; }

    @Override
    void tick(PomodoroTimer timer) {
        if (timer.countDown()) timer.finishFocus();
    }

    @Override
    void pause(PomodoroTimer timer) { timer.change(new PausedState(this)); }

    /** Skipping focus ends the block early; the minutes done still count. */
    @Override
    void skip(PomodoroTimer timer) { timer.finishFocusEarly(); }
}

final class BreakState extends PomodoroState {
    @Override
    String label() { return "Break"; }

    @Override
    boolean isRunning() { return true; }

    @Override
    void tick(PomodoroTimer timer) {
        if (timer.countDown()) timer.finishBreak();
    }

    @Override
    void pause(PomodoroTimer timer) { timer.change(new PausedState(this)); }

    @Override
    void skip(PomodoroTimer timer) { timer.finishBreak(); }
}

final class PausedState extends PomodoroState {
    private final PomodoroState before;

    PausedState(PomodoroState before) { this.before = before; }

    @Override
    String label() { return "Paused"; }

    @Override
    boolean isFocus() { return before.isFocus(); }

    @Override
    void resume(PomodoroTimer timer) { timer.change(before); }

    @Override
    void skip(PomodoroTimer timer) { before.skip(timer); }
}
