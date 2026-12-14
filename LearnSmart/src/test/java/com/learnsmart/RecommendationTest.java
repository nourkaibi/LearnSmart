package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.SimulatedAIService;
import com.learnsmart.data.CourseCatalog;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.ScoreGoal;
import com.learnsmart.models.Student;
import com.learnsmart.services.RecommendationService;
import com.learnsmart.strategies.GoalBasedStrategy;
import com.learnsmart.strategies.Recommendation;
import com.learnsmart.strategies.WeaknessBasedStrategy;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RecommendationTest {
    private final Student student = SampleData.createSampleStudent();
    private final RecommendationService service = new RecommendationService(
            new WeaknessBasedStrategy(), new SimulatedAIService(new Random(1)));

    /** The six sample courses without any results. */
    private static Student newStudent() {
        Student fresh = new Student(2, "New", "new@example.com");
        CourseCatalog.createCourses().forEach(fresh::enrollInCourse);
        return fresh;
    }

    private static void takeQuiz(Student who, int courseId, List<String> answers) {
        var quiz = who.findCourse(courseId).orElseThrow().getQuizzes().get(0);
        who.recordAttempt(quiz.evaluate(answers));
    }

    @Test
    void asksForAQuizWhenThereAreNoResults() {
        Student fresh = newStudent();
        Recommendation result = service.recommend(fresh);
        assertEquals("Take a first quiz", result.headline());
        assertTrue(service.practiceFor(fresh, result).isEmpty());
    }

    @Test
    void poorDatabaseQuizRecommendsDatabaseResourcesAndAPracticeQuiz() {
        takeQuiz(student, 4, List.of("C", "T", "A", "A", "15", "B", "F", "A"));
        Recommendation result = service.recommend(student);
        assertTrue(result.headline().contains("IT 300"));
        assertEquals("SQL", result.practiceTopic());
        assertEquals("SQL joins and aggregation", result.resources().get(0).getTitle());

        Course database = student.findCourse(4).orElseThrow();
        Quiz practice = service.practiceFor(student, result).orElseThrow();
        assertTrue(database.hasQuiz(practice));
        assertTrue(practice.isGenerated(), "marked as written by the AI");
        assertFalse(practice.getQuestions().isEmpty());
        assertTrue(practice.getQuestions().stream().allMatch(q -> q.getTopic().equals("SQL")));
        // The practice quiz can be taken and is recorded like any other quiz.
        var attempt = practice.evaluate(practice.getQuestions().stream()
                .map(q -> q.toDraft().answer()).toList());
        assertTrue(student.recordAttempt(attempt));
        assertEquals(100.0, attempt.getPercentage(), 0.001);
    }

    @Test
    void lowestScoringCourseIsChosen() {
        Student fresh = newStudent();
        takeQuiz(fresh, 4, List.of("C", "T", "B", "D", "20", "B", "F", "A"));
        takeQuiz(fresh, 2, Collections.nCopies(8, ""));
        assertTrue(service.recommend(fresh).headline().contains("BCOR 110"));
    }

    @Test
    void passingScoresDoNotCreateAWeakness() {
        Student fresh = newStudent();
        takeQuiz(fresh, 4, List.of("C", "T", "B", "D", "20", "A", "T", "C"));
        assertEquals("No weak course detected", service.recommend(fresh).headline());
    }

    @Test
    void goalStrategyPicksTheGoalClosestToItsTargetAndItsWeakestTopic() {
        service.setStrategy(new GoalBasedStrategy());
        // Completion: Calculus 78%, BI 0%, OOP 85%, Supply Chain time 25%.
        Recommendation result = service.recommend(student);
        assertTrue(result.headline().contains("OOP"));
        // The two wrong OOP answers in the sample data are about interfaces.
        assertEquals("Interfaces", result.practiceTopic());
        assertEquals("Interfaces", result.resources().get(0).getTopic());
    }

    @Test
    void goalStrategyHandlesNoGoalsAndAllGoalsDone() {
        service.setStrategy(new GoalBasedStrategy());
        Student fresh = newStudent();
        assertEquals("Set a learning goal", service.recommend(fresh).headline());
        fresh.addLearningGoal(new ScoreGoal("Pass calculus", fresh.findCourse(2).orElseThrow(), 50));
        takeQuiz(fresh, 2, List.of("6", "F", "45", "A", "20", "B", "C", "15"));
        assertEquals("All goals completed", service.recommend(fresh).headline());
    }

    @Test
    void practiceQuizNeedsMaterialAboutTheTopic() {
        Course course = student.findCourse(1).orElseThrow();
        assertThrows(IllegalStateException.class, () -> service.createPracticeQuiz(
                student, course, "Quantum physics", Difficulty.BEGINNER, 3));
        assertEquals(2, course.getQuizzes().size());
    }

    @Test
    void practiceQuizzesGetDifferentTitles() {
        Course course = student.findCourse(3).orElseThrow();
        Quiz first = service.createPracticeQuiz(student, course, "Inventory", Difficulty.BEGINNER, 2);
        Quiz second = service.createPracticeQuiz(student, course, "Inventory", Difficulty.BEGINNER, 2);
        assertNotEquals(first.getTitle(), second.getTitle());
        assertNotEquals(first.getQuizId(), second.getQuizId());
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.setStrategy(null));
        Course other = new Course(99, "X", "Other", "Not followed");
        assertThrows(IllegalArgumentException.class,
                () -> service.createPracticeQuiz(student, other, "SQL", Difficulty.BEGINNER, 3));
    }
}
