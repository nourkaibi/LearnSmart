package com.learnsmart.questions;

import java.util.List;
import java.util.Locale;

/**
 * The editable fields of any question, used by the question editors, the
 * course files and the AI. {@link #build()} validates the fields and creates
 * the matching Question subclass.
 *
 * @param options the options of a multiple-choice question (empty for other types)
 * @param answer  a letter (MCQ), "true"/"false" (TF) or a number (NUM)
 */
public record QuestionDraft(QuestionType type, String topic, String text, List<String> options,
                            String answer, String explanation, int points) {

    /** Numeric answers are accepted within this distance of the correct value. */
    public static final double NUMERIC_TOLERANCE = 0.01;

    public QuestionDraft {
        if (type == null) throw new IllegalArgumentException("Choose a question type.");
        options = options == null ? List.of() : List.copyOf(options);
    }

    /** A draft that uses the default points of its type. */
    public static QuestionDraft of(QuestionType type, String topic, String text,
                                   List<String> options, String answer, String explanation) {
        return new QuestionDraft(type, topic, text, options, answer, explanation,
                type.defaultPoints());
    }

    /** Creates the question. Throws IllegalArgumentException with a readable message. */
    public Question build() {
        String value = answer == null ? "" : answer.trim();
        return switch (type) {
            case MULTIPLE_CHOICE -> {
                if (value.length() != 1 || !Character.isLetter(value.charAt(0)))
                    throw new IllegalArgumentException("The correct answer must be one letter.");
                yield new MultipleChoiceQuestion(text, points, topic, explanation,
                        options.stream().map(o -> o == null ? null : o.trim()).toList(),
                        value.charAt(0));
            }
            case TRUE_FALSE -> {
                String lower = value.toLowerCase(Locale.ROOT);
                if (!List.of("true", "false", "t", "f").contains(lower))
                    throw new IllegalArgumentException("The answer must be true or false.");
                yield new TrueFalseQuestion(text, points, topic, explanation, lower.startsWith("t"));
            }
            case NUMERIC -> {
                if (!value.matches("-?\\d+(\\.\\d+)?"))
                    throw new IllegalArgumentException("The answer must be a number such as 25 or -1.5.");
                yield new NumericQuestion(text, points, topic, explanation,
                        Double.parseDouble(value), NUMERIC_TOLERANCE);
            }
        };
    }
}
