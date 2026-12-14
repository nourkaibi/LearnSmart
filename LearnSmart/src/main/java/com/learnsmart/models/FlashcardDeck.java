package com.learnsmart.models;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A student's flashcards. Wrong quiz answers become cards automatically. */
public class FlashcardDeck implements Serializable {
    private static final long serialVersionUID = 2L;

    private final List<Flashcard> cards = new ArrayList<>();

    public List<Flashcard> getCards() { return Collections.unmodifiableList(cards); }

    public List<Flashcard> due(LocalDate today) {
        return cards.stream().filter(c -> c.isDue(today)).toList();
    }

    public long mastered() { return cards.stream().filter(Flashcard::isMastered).count(); }

    /** Adds a card unless the same front already exists. */
    public boolean add(Flashcard card) {
        if (card == null || cards.stream().anyMatch(c -> c.getFront().equals(card.getFront()))) return false;
        cards.add(card);
        return true;
    }

    public boolean remove(Flashcard card) { return cards.remove(card); }

    /** One card per wrong answer: the question on the front, answer and explanation on the back. */
    public int addMistakes(QuizAttempt attempt, Course course, LocalDate today) {
        int added = 0;
        for (AnswerRecord mistake : attempt.getMistakes()) {
            var q = mistake.question();
            String back = "Answer: " + q.getCorrectAnswer() + "\n" + q.getExplanation();
            if (add(new Flashcard(course, q.getPrompt(), back, today))) added++;
        }
        return added;
    }

    void removeCourse(Course course) { cards.removeIf(c -> c.getCourse() == course); }
}
