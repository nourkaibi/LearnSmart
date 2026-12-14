package com.learnsmart.coach;

/**
 * Something Pip says. A thought is a quiet idea (shown in a cloud bubble);
 * otherwise it is a reminder or a reaction (a speech bubble).
 */
public record CoachMessage(Mood mood, String text, boolean thought) {
    public static CoachMessage say(Mood mood, String text) { return new CoachMessage(mood, text, false); }

    public static CoachMessage think(Mood mood, String text) { return new CoachMessage(mood, text, true); }
}
