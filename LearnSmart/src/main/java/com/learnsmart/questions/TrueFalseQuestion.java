package com.learnsmart.questions;

import java.util.Locale;

/** A statement that is either true or false. */
public class TrueFalseQuestion extends Question {
    private static final long serialVersionUID = 2L;
    private final boolean correctAnswer;

    public TrueFalseQuestion(String text, int points, String topic, String explanation,
                             boolean correctAnswer) {
        super(text, points, topic, explanation);
        this.correctAnswer = correctAnswer;
    }

    @Override
    public String getPrompt() { return "True or false? " + getText(); }

    @Override
    public java.util.List<Choice> getChoices() {
        return java.util.List.of(new Choice("true", "True"), new Choice("false", "False"));
    }

    @Override
    public String getAnswerHint() { return "true/false or T/F"; }

    @Override
    public boolean isValidAnswer(String answer) { return parse(answer) != null; }

    @Override
    public boolean checkAnswer(String answer) {
        Boolean value = parse(answer);
        return value != null && value == correctAnswer;
    }

    @Override
    public String getCorrectAnswer() { return correctAnswer ? "True" : "False"; }

    private static Boolean parse(String answer) {
        if (answer == null) return null;
        return switch (answer.trim().toLowerCase(Locale.ROOT)) {
            case "true", "t" -> Boolean.TRUE;
            case "false", "f" -> Boolean.FALSE;
            default -> null;
        };
    }

    @Override
    public QuestionType getType() { return QuestionType.TRUE_FALSE; }

    @Override
    public QuestionDraft toDraft() {
        return new QuestionDraft(getType(), getTopic(), getText(), java.util.List.of(),
                String.valueOf(correctAnswer), getExplanation(), getPoints());
    }
}
