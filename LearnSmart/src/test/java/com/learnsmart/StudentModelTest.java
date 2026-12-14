package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.ScoreGoal;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudentRegistry;
import com.learnsmart.models.StudyTimeGoal;
import com.learnsmart.models.StudySession;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class StudentModelTest {
    private final Student student = SampleData.createSampleStudent();

    @Test
    void duplicateCourseIdsAndCodesAreRejected() {
        assertFalse(student.enrollInCourse(new Course(1, "X", "Duplicate", "Duplicate ID")));
        assertFalse(student.enrollInCourse(new Course(50, "it 320", "Duplicate", "Duplicate code")));
        assertEquals(6, student.getCourses().size());
    }

    @Test
    void exposedCollectionsCannotBeModified() {
        assertThrows(UnsupportedOperationException.class, () -> student.getCourses().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> student.getProgress().getGoals().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> student.getCourses().get(0).getQuizzes().clear());
    }

    @Test
    void duplicateGoalsAreRejected() {
        Course course = student.findCourse(2).orElseThrow();
        assertFalse(student.addLearningGoal(new ScoreGoal("reach 80% in calculus", course, 90)));
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Student(1, "A", "not-an-email"));
        Course course = student.findCourse(1).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> new ScoreGoal("g", course, 101));
        assertThrows(IllegalArgumentException.class, () -> new StudyTimeGoal("g", course, 0));
        assertThrows(IllegalArgumentException.class, () -> new ScoreGoal(" ", course, 50));
    }

    // ---------- editing ----------

    @Test
    void courseCanBeEditedButNotGivenAnotherCoursesCode() {
        Course calculus = student.findCourse(2).orElseThrow();
        student.editCourse(calculus, "MATH 101", "Business Maths", "New description");
        assertEquals("MATH 101", calculus.getCode());
        assertEquals("Business Maths", calculus.getName());
        assertThrows(IllegalArgumentException.class,
                () -> student.editCourse(calculus, "IT 320", "x", "y"));
        assertThrows(IllegalArgumentException.class,
                () -> student.editCourse(calculus, "MATH 101", " ", "y"));
        assertEquals("Business Maths", calculus.getName());
    }

    @Test
    void noteCanBeEditedAndDeleted() {
        Course course = student.findCourse(4).orElseThrow();
        LearningResource note = course.getResources().get(0);
        note.update("Keys", "New text.", "Databases", "Video", Difficulty.ADVANCED);
        assertEquals("Video", note.getResourceType());
        assertThrows(IllegalArgumentException.class,
                () -> note.update("", "x", "t", "y", Difficulty.BEGINNER));
        assertEquals("Keys", note.getTitle());
        assertTrue(course.removeResource(note));
        assertEquals(3, course.getResources().size());
    }

    @Test
    void goalCanBeEditedAndDeleted() {
        LearningGoal goal = student.getProgress().getGoals().get(0);
        student.editGoal(goal, "Reach 70% in Calculus", 70);
        assertEquals(70, goal.getTarget(), 0.001);
        assertThrows(IllegalArgumentException.class,
                () -> student.editGoal(goal, "Reach 90% in OOP", 70));
        assertThrows(IllegalArgumentException.class, () -> student.editGoal(goal, "x", 150));
        assertTrue(student.removeGoal(goal));
        assertEquals(3, student.getProgress().getGoals().size());
    }

    @Test
    void deletingACourseDeletesItsGoalsSessionsAndResults() {
        Course oop = student.findCourse(5).orElseThrow();
        int goals = student.getProgress().getGoals().size();
        int sessions = student.getProgress().getSessions().size();
        int attempts = student.getProgress().getAttempts().size();
        assertTrue(student.removeCourse(oop));
        assertEquals(goals - 1, student.getProgress().getGoals().size());
        assertEquals(sessions - 1, student.getProgress().getSessions().size());
        assertEquals(attempts - 1, student.getProgress().getAttempts().size());
        assertTrue(student.findCourse(5).isEmpty());
    }

    @Test
    void deletingAQuizDeletesItsResults() {
        Course calculus = student.findCourse(2).orElseThrow();
        Quiz quiz = calculus.getQuizzes().get(0);
        assertTrue(student.getProgress().latestAttempt(quiz).isPresent());
        assertTrue(student.removeQuiz(calculus, quiz));
        assertTrue(student.getProgress().latestAttempt(quiz).isEmpty());
        assertEquals(1, calculus.getQuizzes().size());
    }

    @Test
    void sessionsCanBeDeleted() {
        StudySession session = student.getProgress().getSessions().get(0);
        assertTrue(student.removeStudySession(session));
        assertFalse(student.removeStudySession(session));
    }

    @Test
    void newIdsAreNotUsedYet() {
        int quizId = student.nextQuizId();
        assertTrue(student.getCourses().stream().flatMap(c -> c.getQuizzes().stream())
                .noneMatch(q -> q.getQuizId() == quizId));
        assertTrue(student.findCourse(student.nextCourseId()).isEmpty());
    }

    // ---------- several students ----------

    @Test
    void registryKeepsEmailsUnique() {
        StudentRegistry registry = new StudentRegistry();
        Student first = registry.register("Amira", "amira@example.com");
        Student second = registry.register("Youssef", "youssef@example.com");
        assertNotEquals(first.getStudentId(), second.getStudentId());
        assertThrows(IllegalArgumentException.class, () -> registry.register("Copy", "AMIRA@example.com"));
        assertFalse(registry.add(new Student(9, "Other", "youssef@example.com")));
        assertTrue(registry.remove(first));
        assertTrue(registry.findByEmail("amira@example.com").isEmpty());
        assertEquals(1, registry.getStudents().size());
    }

    @Test
    void studentsDoNotShareCourses() {
        Student other = SampleData.createSampleStudent(2);
        other.addStudySession(new StudySession(LocalDate.now(), 10, other.findCourse(1).orElseThrow(), "t"));
        assertNotSame(student.findCourse(1).orElseThrow(), other.findCourse(1).orElseThrow());
        assertEquals(3, student.getProgress().getSessions().size());
    }
}
