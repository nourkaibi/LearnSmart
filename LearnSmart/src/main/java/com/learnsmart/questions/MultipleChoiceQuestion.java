package com.learnsmart.questions;

import java.util.List;

/** A question with one correct option, answered with its letter (A, B, C...). */
public class MultipleChoiceQuestion extends Question {
    private static final long serialVersionUID = 2L;
    private final List<String> options;
    private final int correctIndex;

    public MultipleChoiceQuestion(String text, int points, String topic, String explanation,
                                  List<String> options, char correctLetter) {
        super(text, points, topic, explanation);
        if (options == null || options.size() < 2 || options.size() > 26)
            throw new IllegalArgumentException("A question needs between 2 and 26 options.");
        if (options.stream().anyMatch(o -> o == null || o.isBlank()))
            throw new IllegalArgumentException("Options cannot be empty.");
        this.options = List.copyOf(options);
        this.correctIndex = Character.toUpperCase(correctLetter) - 'A';
        if (correctIndex < 0 || correctIndex >= this.options.size())
            throw new IllegalArgumentException("Correct answer must identify one of the options.");
    }

    @Override
    public String getPrompt() {
        StringBuilder prompt = new StringBuilder(getText());
        for (int i = 0; i < options.size(); i++)
            prompt.append("\n  ").append((char) ('A' + i)).append(". ").append(options.get(i));
        return prompt.toString();
    }

    @Override
    public List<Choice> getChoices() {
        return java.util.stream.IntStream.range(0, options.size())
                .mapToObj(i -> {
                    String letter = String.valueOf((char) ('A' + i));
                    return new Choice(letter, letter + ". " + options.get(i));
                })
                .toList();
    }

    @Override
    public String getAnswerHint() {
        return "letter A-" + (char) ('A' + options.size() - 1);
    }

    @Override
    public boolean isValidAnswer(String answer) { return indexOf(answer) >= 0; }

    @Override
    public boolean checkAnswer(String answer) { return indexOf(answer) == correctIndex; }

    @Override
    public String getCorrectAnswer() {
        return (char) ('A' + correctIndex) + ". " + options.get(correctIndex);
    }

    private int indexOf(String answer) {
        if (answer == null || answer.trim().length() != 1) return -1;
        int index = Character.toUpperCase(answer.trim().charAt(0)) - 'A';
        return index >= 0 && index < options.size() ? index : -1;
    }

    @Override
    public QuestionType getType() { return QuestionType.MULTIPLE_CHOICE; }

    @Override
    public QuestionDraft toDraft() {
        return new QuestionDraft(getType(), getTopic(), getText(), options,
                String.valueOf((char) ('A' + correctIndex)), getExplanation(), getPoints());
    }
}
