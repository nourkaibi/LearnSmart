package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.ScoreGoal;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudyTimeGoal;
import com.learnsmart.models.StudySession;
import com.learnsmart.services.ProgressTracker;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProgressTrackerTest {
    private static final List<String> CALCULUS_KEY = List.of("6", "F", "45", "A", "20", "B", "C", "15");
    private final ProgressTracker tracker = new ProgressTracker();

    @Test
    void sampleDataHasRealResultsBehindEveryNumber() {
        Student student = SampleData.createSampleStudent();
        assertEquals(180, tracker.totalStudyMinutes(student));
        assertEquals(60, tracker.studyMinutes(student, student.findCourse(4).orElseThrow()));
        assertEquals(2, student.getProgress().getAttempts().size());
        // Each goal's completion comes from the recorded data.
        double expected = student.getProgress().getGoals().stream()
                .mapToDouble(g -> g.percentComplete(student.getProgress())).average().orElseThrow();
        assertEquals(expected, tracker.averageGoalProgress(student), 0.001);
        assertEquals(0, tracker.completedGoals(student));
        assertEquals(25.0, student.getProgress().getGoals().get(3).percentComplete(student.getProgress()), 0.001);
    }

    @Test
    void emptyStudentHasZeroProgress() {
        Student student = new Student(2, "Test", "test@example.com");
        assertEquals(0, tracker.totalStudyMinutes(student));
        assertEquals(0.0, tracker.averageGoalProgress(student), 0.001);
        assertEquals(0, tracker.completedGoals(student));
    }

    @Test
    void scoreGoalFollowsOnlyTheQuizzesOfItsCourse() {
        Student student = SampleData.createSampleStudent();
        Course calculus = student.findCourse(2).orElseThrow();
        assertTrue(student.recordAttempt(calculus.getQuizzes().get(0).evaluate(CALCULUS_KEY)));
        var goals = student.getProgress().getGoals();
        assertEquals(100.0, goals.get(0).measure(student.getProgress()), 0.001);
        assertEquals(0.0, goals.get(1).measure(student.getProgress()), 0.001);
        assertEquals(1, tracker.completedGoals(student));
        assertEquals(100.0, tracker.courseScore(student, calculus).orElseThrow(), 0.001);
    }

    @Test
    void scoreGoalKeepsTheBestResultWhileCourseScoreShowsTheLatest() {
        Student student = SampleData.createSampleStudent();
        Course calculus = student.findCourse(2).orElseThrow();
        var quiz = calculus.getQuizzes().get(0);
        student.recordAttempt(quiz.evaluate(CALCULUS_KEY));
        student.recordAttempt(quiz.evaluate(Collections.nCopies(8, "")));
        LearningGoal goal = student.getProgress().getGoals().get(0);
        assertEquals(100.0, goal.measure(student.getProgress()), 0.001);
        assertTrue(goal.isCompleted(student.getProgress()));
        assertEquals(0.0, tracker.courseScore(student, calculus).orElseThrow(), 0.001);
    }

    @Test
    void studyTimeGoalIsReachedBySessions() {
        Student student = SampleData.createSampleStudent();
        Course supplyChain = student.findCourse(3).orElseThrow();
        LearningGoal goal = student.getProgress().getGoals().get(3);
        assertTrue(goal instanceof StudyTimeGoal);
        assertEquals(90.0, goal.remaining(student.getProgress()), 0.001);
        student.addStudySession(new StudySession(LocalDate.now(), 90, supplyChain, "EOQ"));
        assertTrue(goal.isCompleted(student.getProgress()));
        assertEquals(100.0, goal.percentComplete(student.getProgress()), 0.001);
    }

    @Test
    void deletingASessionLowersTheGoalAgain() {
        Student student = SampleData.createSampleStudent();
        LearningGoal goal = student.getProgress().getGoals().get(3);
        StudySession session = student.getProgress().getSessions().stream()
                .filter(s -> s.getCourse() == goal.getCourse()).findFirst().orElseThrow();
        student.removeStudySession(session);
        assertEquals(0.0, goal.measure(student.getProgress()), 0.001);
    }

    @Test
    void quizTakenCountsPerCourse() {
        Student student = SampleData.createSampleStudent();
        Course calculus = student.findCourse(2).orElseThrow();
        assertEquals(1, tracker.quizzesTaken(student, calculus));
        QuizAttempt second = calculus.getQuizzes().get(1).evaluate(List.of("48", "T", "A", "C", "6"));
        student.recordAttempt(second);
        assertEquals(2, tracker.quizzesTaken(student, calculus));
    }

    @Test
    void sessionsForCoursesNotFollowedAreRejected() {
        Student student = SampleData.createSampleStudent();
        Course other = new Course(99, "X", "Other", "Not enrolled");
        assertFalse(student.addStudySession(new StudySession(LocalDate.now(), 30, other, "Topic")));
        assertFalse(student.addLearningGoal(new ScoreGoal("Other goal", other, 50)));
        assertEquals(180, tracker.totalStudyMinutes(student));
    }

    @Test
    void invalidStudySessionsAreRejected() {
        Course course = new Course(1, "X", "Name", "Description");
        assertThrows(IllegalArgumentException.class,
                () -> new StudySession(LocalDate.now().plusDays(1), 30, course, "t"));
        assertThrows(IllegalArgumentException.class,
                () -> new StudySession(LocalDate.now(), 0, course, "t"));
    }
}
