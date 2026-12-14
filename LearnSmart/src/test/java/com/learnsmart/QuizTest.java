package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.data.CourseCatalog;
import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.questions.MultipleChoiceQuestion;
import com.learnsmart.questions.NumericQuestion;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionDraft;
import com.learnsmart.questions.QuestionType;
import com.learnsmart.questions.TrueFalseQuestion;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class QuizTest {
    private Quiz smallQuiz() {
        Quiz quiz = new Quiz(1, "Test quiz");
        quiz.addQuestion(new MultipleChoiceQuestion("Pick B", 2, "choice", "B",
                List.of("one", "two"), 'B'));
        quiz.addQuestion(new TrueFalseQuestion("True", 1, "logic", "yes", true));
        quiz.addQuestion(new NumericQuestion("2.5?", 3, "maths", "2.5", 2.5, 0.01));
        return quiz;
    }

    @Test
    void allCorrectAnswersGiveFullMarks() {
        QuizAttempt attempt = smallQuiz().evaluate(List.of("b", "T", "2,5"));
        assertEquals(6, attempt.getScore());
        assertEquals(100.0, attempt.getPercentage(), 0.001);
        assertTrue(attempt.getMistakes().isEmpty());
    }

    @Test
    void wrongAnswersAreRecordedWithTheirTopics() {
        QuizAttempt attempt = smallQuiz().evaluate(List.of("A", "true", "7"));
        assertEquals(1, attempt.getScore());
        assertEquals(2, attempt.getMistakes().size());
        assertEquals("A", attempt.getMistakes().get(0).givenAnswer());
        assertEquals(List.of("choice", "maths"), attempt.getWeakTopics());
    }

    @Test
    void answerCountMustMatchQuestionCount() {
        assertThrows(IllegalArgumentException.class, () -> smallQuiz().evaluate(List.of("B")));
        assertThrows(IllegalArgumentException.class, () -> smallQuiz().evaluate(null));
    }

    @Test
    void emptyQuizCannotBeEvaluated() {
        assertThrows(IllegalStateException.class, () -> new Quiz(2, "Empty").evaluate(List.of()));
    }

    @Test
    void invalidInputFormatsAreDetected() {
        var questions = smallQuiz().getQuestions();
        assertFalse(questions.get(0).isValidAnswer("C"));
        assertFalse(questions.get(1).isValidAnswer("maybe"));
        assertFalse(questions.get(2).isValidAnswer("abc"));
        assertFalse(questions.get(2).isValidAnswer("NaN"));
        assertFalse(questions.get(2).isValidAnswer("1,000"));
    }

    @Test
    void numericToleranceIsApplied() {
        NumericQuestion question = new NumericQuestion("q", 1, "t", "e", 126.49, 0.01);
        assertTrue(question.checkAnswer("126.50"));
        assertFalse(question.checkAnswer("126.52"));
    }

    @Test
    void correctOptionMustExist() {
        assertThrows(IllegalArgumentException.class, () -> new MultipleChoiceQuestion(
                "q", 1, "t", "e", List.of("one", "two"), 'C'));
    }

    // ---------- shuffling ----------

    @Test
    void shuffledQuizIsMarkedInTheOrderItWasAsked() {
        Quiz quiz = smallQuiz();
        List<Question> order = quiz.shuffledQuestions(new Random(4));
        assertEquals(new java.util.HashSet<>(quiz.getQuestions()), new java.util.HashSet<>(order));
        List<String> answers = order.stream().map(q -> q.toDraft().answer()).toList();
        QuizAttempt attempt = quiz.evaluate(order, answers);
        assertEquals(100.0, attempt.getPercentage(), 0.001);
        assertEquals(order.get(0), attempt.getAnswers().get(0).question());
    }

    @Test
    void shufflingDoesNotChangeTheQuizItself() {
        Quiz quiz = smallQuiz();
        List<Question> before = new ArrayList<>(quiz.getQuestions());
        for (int seed = 0; seed < 5; seed++) quiz.shuffledQuestions(new Random(seed));
        assertEquals(before, quiz.getQuestions());
    }

    @Test
    void everyQuestionMustBeAskedExactlyOnce() {
        Quiz quiz = smallQuiz();
        Question first = quiz.getQuestions().get(0);
        assertThrows(IllegalArgumentException.class,
                () -> quiz.evaluate(List.of(first, first, first), List.of("B", "B", "B")));
        Question stranger = new TrueFalseQuestion("x", 1, "t", "e", true);
        List<Question> wrong = new ArrayList<>(quiz.getQuestions());
        wrong.set(2, stranger);
        assertThrows(IllegalArgumentException.class, () -> quiz.evaluate(wrong, List.of("B", "T", "T")));
    }

    // ---------- editing ----------

    @Test
    void questionsCanBeReplacedAndRemoved() {
        Quiz quiz = smallQuiz();
        Question old = quiz.getQuestions().get(1);
        Question edited = new TrueFalseQuestion("False now", 1, "logic", "no", false);
        quiz.replaceQuestion(old, edited);
        assertEquals(edited, quiz.getQuestions().get(1));
        assertTrue(quiz.removeQuestion(edited));
        assertEquals(2, quiz.getQuestions().size());
        assertThrows(IllegalArgumentException.class, () -> quiz.replaceQuestion(old, edited));
        assertThrows(IllegalArgumentException.class, () -> quiz.rename(" "));
    }

    @Test
    void oldResultsKeepTheirScoreWhenTheQuizChanges() {
        Quiz quiz = smallQuiz();
        QuizAttempt attempt = quiz.evaluate(List.of("B", "T", "0"));
        quiz.addQuestion(new TrueFalseQuestion("Added later", 5, "t", "e", true));
        assertEquals(3, attempt.getScore());
        assertEquals(6, attempt.getTotalPoints());
        assertEquals(50.0, attempt.getPercentage(), 0.001);
    }

    // ---------- question drafts ----------

    @Test
    void everyQuestionTypeSurvivesADraftRoundTrip() {
        for (Question question : smallQuiz().getQuestions()) {
            Question copy = question.toDraft().build();
            assertEquals(question.getClass(), copy.getClass());
            assertEquals(question.getCorrectAnswer(), copy.getCorrectAnswer());
            assertEquals(question.getPoints(), copy.getPoints());
            assertEquals(question.toDraft(), copy.toDraft());
        }
    }

    @Test
    void invalidDraftsGiveReadableErrors() {
        assertThrows(IllegalArgumentException.class, () -> QuestionDraft.of(QuestionType.TRUE_FALSE,
                "t", "q", List.of(), "maybe", "e").build());
        assertThrows(IllegalArgumentException.class, () -> QuestionDraft.of(QuestionType.NUMERIC,
                "t", "q", List.of(), "ten", "e").build());
        assertThrows(IllegalArgumentException.class, () -> QuestionDraft.of(QuestionType.MULTIPLE_CHOICE,
                "t", "q", List.of("a", "b"), "AB", "e").build());
        assertThrows(IllegalArgumentException.class, () -> QuestionDraft.of(QuestionType.MULTIPLE_CHOICE,
                "t", "q", List.of("only one"), "A", "e").build());
        assertThrows(IllegalArgumentException.class, () -> QuestionDraft.of(QuestionType.TRUE_FALSE,
                " ", "q", List.of(), "true", "e").build());
    }

    // ---------- sample quizzes ----------

    /** The answer keys of the two quizzes of all six courses, in course order. */
    @Test
    void everyCourseQuizAcceptsItsAnswerKey() {
        List<List<List<String>>> keys = List.of(
                List.of(List.of("600", "A", "-1.5", "C", "F", "D", "B", "T"), List.of("500", "T", "A", "F", "B")),
                List.of(List.of("6", "F", "45", "A", "20", "B", "C", "15"), List.of("48", "T", "A", "C", "6")),
                List.of(List.of("126.49", "B", "260", "T", "150", "F", "D", "A"), List.of("200", "14", "T", "D", "F")),
                List.of(List.of("C", "T", "B", "D", "20", "A", "T", "C"), List.of("B", "F", "A", "T", "C")),
                List.of(List.of("B", "T", "D", "T", "B", "A", "C", "T"), List.of("F", "A", "B", "T", "D")),
                List.of(List.of("B", "T", "A", "C", "D", "F", "B", "F"), List.of("B", "F", "C", "F", "A")));
        List<Course> courses = CourseCatalog.createCourses();
        assertEquals(keys.size(), courses.size());
        for (int i = 0; i < courses.size(); i++) {
            assertEquals(2, courses.get(i).getQuizzes().size(), courses.get(i).getName());
            for (int q = 0; q < 2; q++) {
                QuizAttempt attempt = courses.get(i).getQuizzes().get(q).evaluate(keys.get(i).get(q));
                assertEquals(100.0, attempt.getPercentage(), 0.001, courses.get(i).getName() + " quiz " + (q + 1));
            }
        }
    }

    @Test
    void everyQuestionTopicHasAStudyResource() {
        for (Course course : CourseCatalog.createCourses())
            for (Quiz quiz : course.getQuizzes())
                for (var question : quiz.getQuestions())
                    assertFalse(course.findResourcesByTopic(question.getTopic()).isEmpty(),
                            course.getName() + ": " + question.getTopic());
    }

    @Test
    void sampleQuizIdsAreUnique() {
        List<Integer> ids = CourseCatalog.createCourses().stream()
                .flatMap(c -> c.getQuizzes().stream()).map(Quiz::getQuizId).toList();
        assertEquals(ids.size(), ids.stream().distinct().count());
    }
}
