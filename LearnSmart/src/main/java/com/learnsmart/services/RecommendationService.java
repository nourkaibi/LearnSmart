package com.learnsmart.services;

import com.learnsmart.ai.AIService;
import com.learnsmart.ai.PracticeRequest;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.Student;
import com.learnsmart.questions.Question;
import com.learnsmart.strategies.Recommendation;
import com.learnsmart.strategies.RecommendationStrategy;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Runs the chosen strategy and turns AI practice questions into quizzes. */
public final class RecommendationService {
    public static final int PRACTICE_QUESTIONS = 5;

    private final AIService aiService;
    private RecommendationStrategy strategy;

    public RecommendationService(RecommendationStrategy strategy, AIService aiService) {
        if (aiService == null) throw new IllegalArgumentException("An AI service is required.");
        this.aiService = aiService;
        setStrategy(strategy);
    }

    public void setStrategy(RecommendationStrategy strategy) {
        if (strategy == null)
            throw new IllegalArgumentException("Recommendation strategy cannot be null.");
        this.strategy = strategy;
    }

    public Recommendation recommend(Student student) {
        if (student == null) throw new IllegalArgumentException("A student is required.");
        return strategy.recommend(student);
    }

    /** A practice quiz for the course and topic of a recommendation, if it has one. */
    public Optional<Quiz> practiceFor(Student student, Recommendation recommendation) {
        if (!recommendation.hasPractice()) return Optional.empty();
        return Optional.of(createPracticeQuiz(student, recommendation.course(),
                recommendation.practiceTopic(), Difficulty.INTERMEDIATE, PRACTICE_QUESTIONS));
    }

    /**
     * Asks the AI for questions, puts them in a new quiz and adds it to the course,
     * so the practice can be taken and marked like any other quiz.
     *
     * @throws IllegalStateException if no question could be generated
     */
    public Quiz createPracticeQuiz(Student student, Course course, String topic,
                                   Difficulty difficulty, int count) {
        List<Question> questions = generatePractice(student, course, topic, difficulty, count, List.of());
        return savePracticeQuiz(student, course, practiceTitle(course, topic), questions);
    }

    /**
     * Only generates the questions, so the student can review, edit or remove
     * them before saving. {@code sources} limits them to some notes (for example
     * one lecture); empty means "the notes about the topic".
     */
    public List<Question> generatePractice(Student student, Course course, String topic,
                                           Difficulty difficulty, int count,
                                           List<LearningResource> sources) {
        if (student == null || course == null || !student.getCourses().contains(course))
            throw new IllegalArgumentException("Choose one of your courses.");
        List<LearningResource> library = student.getCourses().stream()
                .flatMap(c -> c.getResources().stream()).toList();
        List<Question> questions = aiService.generateQuestions(
                new PracticeRequest(topic, difficulty, count, library, sources));
        if (questions.isEmpty())
            throw new IllegalStateException("No practice questions could be made about \""
                    + topic.trim() + "\". Add a note or a lecture about this topic, or connect a real AI provider.");
        return questions;
    }

    /** Puts reviewed questions into a new quiz of the course. */
    public Quiz savePracticeQuiz(Student student, Course course, String title, List<Question> questions) {
        if (!student.getCourses().contains(course))
            throw new IllegalArgumentException("Choose one of your courses.");
        if (questions == null || questions.isEmpty())
            throw new IllegalArgumentException("Keep at least one question.");
        Quiz quiz = new Quiz(student.nextQuizId(), title);
        quiz.setGenerated(true);
        questions.forEach(quiz::addQuestion);
        course.addQuiz(quiz);
        return quiz;
    }

    /** "Practice: SQL (2026-12-01)", with " #2" etc. if that title is already used in the course. */
    public static String practiceTitle(Course course, String topic) {
        String title = "Practice: " + topic.trim() + " (" + LocalDate.now() + ")";
        int number = 2;
        String unique = title;
        while (titleUsed(course, unique)) unique = title + " #" + number++;
        return unique;
    }

    private static boolean titleUsed(Course course, String title) {
        return course.getQuizzes().stream().anyMatch(q -> q.getTitle().equalsIgnoreCase(title));
    }
}
