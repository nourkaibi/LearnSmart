package com.learnsmart.ui;

import com.learnsmart.models.Course;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionDraft;
import com.learnsmart.questions.QuestionType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Asks for the fields of a new or edited question in the console. */
class QuestionForm {
    private final Console console;

    QuestionForm(Console console) { this.console = console; }

    /** A new question, or null if the user goes back. */
    Question create(Course course) {
        QuestionType type = console.choose("QUESTION TYPE", Arrays.asList(QuestionType.values()));
        if (type == null) return null;
        if (!course.getTopics().isEmpty())
            console.print("Topics of this course: " + String.join(", ", course.getTopics()));
        String topic = console.readText("Topic: ");
        String text = console.readText(type == QuestionType.TRUE_FALSE ? "Statement: " : "Question: ");
        List<String> options = type == QuestionType.MULTIPLE_CHOICE ? readOptions() : List.of();
        String answer = console.readText(answerPrompt(type, options.size()));
        String explanation = console.readText("Explanation shown after a mistake: ");
        String points = console.readLine("Points (Enter = " + type.defaultPoints() + "): ");
        return new QuestionDraft(type, topic, text, options, answer, explanation,
                points.isEmpty() ? type.defaultPoints() : parsePoints(points)).build();
    }

    /** The edited question (a new object), keeping the values the user does not change. */
    Question edit(Question question) {
        QuestionDraft d = question.toDraft();
        String topic = console.readOrKeep("Topic", d.topic());
        String text = console.readOrKeep("Text", d.text());
        List<String> options = d.options();
        if (d.type() == QuestionType.MULTIPLE_CHOICE && console.confirm("Change the options?"))
            options = readOptions();
        String answer = console.readOrKeep("Correct answer", d.answer());
        String explanation = console.readOrKeep("Explanation", d.explanation());
        String points = console.readOrKeep("Points", String.valueOf(d.points()));
        return new QuestionDraft(d.type(), topic, text, options, answer, explanation,
                parsePoints(points)).build();
    }

    private static int parsePoints(String points) {
        try {
            return Integer.parseInt(points.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Points must be a whole number.");
        }
    }

    private List<String> readOptions() {
        int count = console.readInt("Number of options (2-6): ", 2, 6);
        List<String> options = new ArrayList<>();
        for (int i = 0; i < count; i++)
            options.add(console.readText("Option " + (char) ('A' + i) + ": "));
        return options;
    }

    private static String answerPrompt(QuestionType type, int options) {
        return switch (type) {
            case MULTIPLE_CHOICE -> "Correct letter (A-" + (char) ('A' + options - 1) + "): ";
            case TRUE_FALSE -> "Correct answer (true/false): ";
            case NUMERIC -> "Correct number: ";
        };
    }
}
