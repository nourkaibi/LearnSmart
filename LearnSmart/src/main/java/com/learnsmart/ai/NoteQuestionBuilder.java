package com.learnsmart.ai;

import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.MultipleChoiceQuestion;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.TrueFalseQuestion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Makes questions that can really be marked from the student's own notes:
 * the correct statement comes from a note about the topic and the wrong ones
 * from notes about other topics. Used by the simulated and the offline service.
 */
final class NoteQuestionBuilder {
    private final Random random;

    NoteQuestionBuilder(Random random) { this.random = random; }

    static List<String> sentences(String text) {
        return Arrays.stream(text.split("(?<=[.!?])\\s+|\\R+"))
                .map(String::trim).filter(s -> s.length() > 20 && s.length() < 400).toList();
    }

    static List<String> sentences(List<LearningResource> notes) {
        List<String> all = new ArrayList<>();
        notes.forEach(n -> all.addAll(sentences(n.getContent())));
        return all;
    }

    /**
     * Up to {@code count} questions. Every sentence about the topic is used first
     * once, then a second time in the other form, then statements from other
     * notes are used as "false" questions, so short notes still give enough questions.
     *
     * @param choiceEvery every n-th first question is multiple choice (0 = never)
     */
    List<Question> build(PracticeRequest request, int choiceEvery) {
        String topic = request.topic();
        List<String> correct = sentences(request.topicNotes());
        List<String> others = new ArrayList<>(sentences(request.otherNotes()));
        Collections.shuffle(others, random);
        if (correct.isEmpty()) return List.of();

        List<Supplier<Question>> first = new ArrayList<>();
        List<Supplier<Question>> second = new ArrayList<>();
        for (int i = 0; i < correct.size(); i++) {
            String sentence = correct.get(i);
            boolean choiceFirst = choiceEvery > 0 && i % choiceEvery == 0;
            Supplier<Question> asChoice = () -> choice(topic, sentence, others);
            Supplier<Question> asStatement = () -> trueStatement(topic, sentence);
            first.add(choiceFirst ? asChoice : asStatement);
            if (choiceEvery > 0) second.add(choiceFirst ? asStatement : asChoice);
        }
        List<Supplier<Question>> falses = new ArrayList<>();
        for (String other : others) falses.add(() -> falseStatement(topic, other));

        // First every sentence once, then alternate second forms and false statements.
        List<Supplier<Question>> order = new ArrayList<>(first);
        for (int i = 0; i < Math.max(second.size(), falses.size()); i++) {
            if (i < falses.size()) order.add(falses.get(i));
            if (i < second.size()) order.add(second.get(i));
        }
        List<Question> questions = new ArrayList<>();
        for (Supplier<Question> next : order) {
            if (questions.size() == request.count()) break;
            Question question = next.get();
            if (question != null) questions.add(question);
        }
        return questions;
    }

    /** "Which statement is about X?" Needs one true and three other statements. */
    Question choice(String topic, String correct, List<String> others) {
        List<String> wrong = pick(others, 3);
        if (wrong.size() < 3) return null;
        List<String> options = new ArrayList<>(wrong);
        int index = random.nextInt(4);
        options.add(index, correct);
        return new MultipleChoiceQuestion("Which statement comes from your notes on " + topic + "?",
                2, topic, "The correct statement is taken from your notes on " + topic + ".",
                options, (char) ('A' + index));
    }

    static Question trueStatement(String topic, String statement) {
        return new TrueFalseQuestion("This statement comes from your notes on " + topic + ": \""
                + statement + "\"", 1, topic, "It is in your notes on " + topic + ".", true);
    }

    static Question falseStatement(String topic, String statement) {
        return new TrueFalseQuestion("This statement comes from your notes on " + topic + ": \""
                + statement + "\"", 1, topic, "It comes from a note about another topic.", false);
    }

    private List<String> pick(List<String> items, int count) {
        List<String> copy = new ArrayList<>(items);
        Collections.shuffle(copy, random);
        return copy.subList(0, Math.min(count, copy.size()));
    }
}
