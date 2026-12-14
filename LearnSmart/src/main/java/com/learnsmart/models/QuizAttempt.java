package com.learnsmart.models;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The stored result of taking a quiz once: every answer plus the score. The
 * total is taken from the answered questions, so editing the quiz later does
 * not change old results.
 */
public class QuizAttempt implements Serializable {
    private static final long serialVersionUID = 2L;

    private final Quiz quiz;
    private final LocalDate date;
    private final List<AnswerRecord> answers;

    QuizAttempt(Quiz quiz, LocalDate date, List<AnswerRecord> answers) {
        this.quiz = quiz;
        this.date = date;
        this.answers = List.copyOf(answers);
    }

    public Quiz getQuiz() { return quiz; }
    public LocalDate getDate() { return date; }
    public List<AnswerRecord> getAnswers() { return answers; }

    public int getScore() {
        return answers.stream().filter(AnswerRecord::correct)
                .mapToInt(a -> a.question().getPoints()).sum();
    }

    public int getTotalPoints() {
        return answers.stream().mapToInt(a -> a.question().getPoints()).sum();
    }

    public double getPercentage() { return 100.0 * getScore() / getTotalPoints(); }

    public List<AnswerRecord> getMistakes() {
        return answers.stream().filter(a -> !a.correct()).toList();
    }

    /** Topics with at least one wrong answer, most missed first. */
    public List<String> getWeakTopics() {
        Map<String, Integer> misses = new LinkedHashMap<>();
        for (AnswerRecord record : getMistakes())
            misses.merge(record.question().getTopic(), 1, Integer::sum);
        return misses.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .map(Map.Entry::getKey)
                .toList();
    }
}
