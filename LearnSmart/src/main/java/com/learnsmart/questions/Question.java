package com.learnsmart.questions;

/**
 * Base class of every question type. A new type implements the abstract
 * methods; Quiz, QuizAttempt and both interfaces work with it unchanged.
 */
public abstract class Question implements java.io.Serializable {
    private static final long serialVersionUID = 2L;

    private final String text;
    private final int points;
    private final String topic;
    private final String explanation;

    protected Question(String text, int points, String topic, String explanation) {
        if (points <= 0) throw new IllegalArgumentException("Points must be positive.");
        this.text = require(text, "Question text");
        this.points = points;
        this.topic = require(topic, "Topic");
        this.explanation = require(explanation, "Explanation");
    }

    private static String require(String value, String label) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(label + " cannot be empty.");
        return value.trim();
    }

    public String getText() { return text; }
    public int getPoints() { return points; }
    public String getTopic() { return topic; }
    public String getExplanation() { return explanation; }

    /** The question as it should be shown to the student. */
    public String getPrompt() { return text; }

    /** Fixed answers to pick from. Empty means the student types the answer. */
    public java.util.List<Choice> getChoices() { return java.util.List.of(); }

    /** Tells the student what kind of input is expected. */
    public abstract String getAnswerHint();

    /** True if the input has an acceptable format (it may still be wrong). */
    public abstract boolean isValidAnswer(String answer);

    /** True if the input is the correct answer. */
    public abstract boolean checkAnswer(String answer);

    /** The correct answer in readable form, shown during the review. */
    public abstract String getCorrectAnswer();

    /** The kind of question, used by editors and course files. */
    public abstract QuestionType getType();

    /** The fields of this question, so that it can be edited or written to a file. */
    public abstract QuestionDraft toDraft();

    /** The type and the beginning of the text, for lists. */
    @Override
    public String toString() {
        String shown = text.length() > 90 ? text.substring(0, 87) + "..." : text;
        return "[" + getType() + "] " + shown;
    }
}
