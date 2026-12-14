package com.learnsmart.data;

import com.learnsmart.questions.MultipleChoiceQuestion;
import com.learnsmart.questions.NumericQuestion;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.TrueFalseQuestion;
import java.util.List;

/** Short helpers that keep the course files readable. */
final class QuestionFactory {
    private QuestionFactory() { }

    /** Multiple choice: 2 points. */
    static Question choice(String topic, String text, char correct, String explanation,
                           String... options) {
        return new MultipleChoiceQuestion(text, 2, topic, explanation, List.of(options), correct);
    }

    /** True or false: 1 point. */
    static Question trueFalse(String topic, String text, boolean correct, String explanation) {
        return new TrueFalseQuestion(text, 1, topic, explanation, correct);
    }

    /** Calculation: 3 points, exact up to 0.01. */
    static Question number(String topic, String text, double correct, String explanation) {
        return new NumericQuestion(text, 3, topic, explanation, correct, 0.01);
    }
}
