package com.learnsmart.questions;

import java.math.BigDecimal;

/** A calculation answered with a number, accepted within a tolerance. */
public class NumericQuestion extends Question {
    private static final long serialVersionUID = 2L;
    private final double correctValue;
    private final double tolerance;

    public NumericQuestion(String text, int points, String topic, String explanation,
                           double correctValue, double tolerance) {
        super(text, points, topic, explanation);
        if (!Double.isFinite(correctValue) || !Double.isFinite(tolerance) || tolerance < 0)
            throw new IllegalArgumentException("Value must be finite and tolerance non-negative.");
        this.correctValue = correctValue;
        this.tolerance = tolerance;
    }

    @Override
    public String getAnswerHint() { return "a number, without spaces or thousands separators"; }

    @Override
    public boolean isValidAnswer(String answer) { return parse(answer) != null; }

    @Override
    public boolean checkAnswer(String answer) {
        Double value = parse(answer);
        return value != null && Math.abs(value - correctValue) <= tolerance + 1e-9;
    }

    @Override
    public String getCorrectAnswer() {
        return BigDecimal.valueOf(correctValue).stripTrailingZeros().toPlainString();
    }

    /** Accepts "2.5" and "2,5". "1,000" is rejected because it is ambiguous. */
    private static Double parse(String answer) {
        if (answer == null) return null;
        String value = answer.trim();
        if (value.matches("-?[1-9]\\d{0,2},\\d{3}")) return null;
        value = value.replace(',', '.');
        if (!value.matches("-?(\\d+(\\.\\d+)?|\\.\\d+)")) return null;
        return Double.parseDouble(value);
    }

    @Override
    public QuestionType getType() { return QuestionType.NUMERIC; }

    @Override
    public QuestionDraft toDraft() {
        return new QuestionDraft(getType(), getTopic(), getText(), java.util.List.of(),
                getCorrectAnswer(), getExplanation(), getPoints());
    }
}
