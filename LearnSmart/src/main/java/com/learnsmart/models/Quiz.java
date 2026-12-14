package com.learnsmart.models;

import com.learnsmart.questions.Question;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

/** An ordered set of questions of any type. */
public class Quiz implements Serializable {
    private static final long serialVersionUID = 2L;

    private final int quizId;
    private String title;
    private final List<Question> questions = new ArrayList<>();
    /** True for quizzes written by the AI (false in data saved by older versions). */
    private boolean generated;

    public Quiz(int quizId, String title) {
        this.quizId = Validate.positive(quizId, "Quiz ID");
        rename(title);
    }

    public int getQuizId() { return quizId; }
    public String getTitle() { return title; }
    public List<Question> getQuestions() { return Collections.unmodifiableList(questions); }

    public boolean isGenerated() { return generated; }

    public void setGenerated(boolean generated) { this.generated = generated; }

    public final void rename(String newTitle) {
        this.title = Validate.text(newTitle, "Quiz title");
    }

    public void addQuestion(Question question) {
        Validate.required(question, "Question");
        if (questions.contains(question))
            throw new IllegalArgumentException("This question is already in the quiz.");
        questions.add(question);
    }

    public boolean removeQuestion(Question question) { return questions.remove(question); }

    /** Puts an edited question in the place of the old one. */
    public void replaceQuestion(Question oldQuestion, Question newQuestion) {
        int index = questions.indexOf(oldQuestion);
        if (index < 0) throw new IllegalArgumentException("The question is not in this quiz.");
        questions.set(index, Validate.required(newQuestion, "Question"));
    }

    public int getTotalPoints() {
        return questions.stream().mapToInt(Question::getPoints).sum();
    }

    /** The questions in a random order. The quiz itself is not changed. */
    public List<Question> shuffledQuestions(Random random) {
        List<Question> copy = new ArrayList<>(questions);
        Collections.shuffle(copy, Validate.required(random, "Random"));
        return copy;
    }

    /** Marks the answers given in the quiz's own question order. */
    public QuizAttempt evaluate(List<String> answers) {
        return evaluate(questions, answers);
    }

    /**
     * Marks answers given in any order of the questions, for example after
     * {@link #shuffledQuestions(Random)}. The attempt keeps that order.
     */
    public QuizAttempt evaluate(List<Question> askedOrder, List<String> answers) {
        if (questions.isEmpty()) throw new IllegalStateException("This quiz has no questions.");
        if (askedOrder == null || askedOrder.size() != questions.size()
                || !new HashSet<>(askedOrder).equals(new HashSet<>(questions)))
            throw new IllegalArgumentException("Every question of the quiz must be asked once.");
        if (answers == null || answers.size() != questions.size())
            throw new IllegalArgumentException("The number of answers must match the number of questions.");
        List<AnswerRecord> records = new ArrayList<>();
        for (int i = 0; i < askedOrder.size(); i++) {
            Question question = askedOrder.get(i);
            String answer = answers.get(i);
            records.add(new AnswerRecord(question, answer, question.checkAnswer(answer)));
        }
        return new QuizAttempt(this, LocalDate.now(), records);
    }

    @Override
    public String toString() {
        return title + " (" + questions.size() + " questions)";
    }
}
