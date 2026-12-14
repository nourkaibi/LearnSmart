package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.AIConfig;
import com.learnsmart.app.AppContext;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudentRegistry;
import com.learnsmart.questions.QuestionDraft;
import com.learnsmart.questions.QuestionType;
import com.learnsmart.storage.FileDataStore;
import com.learnsmart.storage.MemoryDataStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class StorageTest {

    private static Path tempFolder() throws IOException {
        return Files.createTempDirectory("learnsmart-test");
    }

    @Test
    void everythingSurvivesSavingAndLoading() throws IOException {
        StudentRegistry registry = new StudentRegistry();
        Student student = SampleData.createSampleStudent();
        registry.add(student);
        Course oop = student.findCourse(5).orElseThrow();
        Quiz own = new Quiz(student.nextQuizId(), "Own quiz");
        own.addQuestion(QuestionDraft.of(QuestionType.NUMERIC, "Inheritance", "How many superclasses?",
                List.of(), "1", "Single inheritance.").build());
        oop.addQuiz(own);
        student.recordAttempt(own.evaluate(List.of("1")));

        FileDataStore store = new FileDataStore(tempFolder().resolve("sub").resolve("data.ser"));
        store.save(registry);
        Student copy = store.load().orElseThrow().getStudents().get(0);

        assertEquals(student.getName(), copy.getName());
        assertEquals(6, copy.getCourses().size());
        assertEquals(3, copy.findCourse(5).orElseThrow().getQuizzes().size());
        assertEquals(3, copy.getProgress().getAttempts().size());
        // Object links are kept: the goal still points to the course the student follows.
        LearningGoal goal = copy.getProgress().getGoals().get(2);
        assertSame(copy.findCourse(5).orElseThrow(), goal.getCourse());
        LearningGoal original = student.getProgress().getGoals().get(2);
        assertEquals(original.measure(student.getProgress()), goal.measure(copy.getProgress()), 0.001);
        assertTrue(goal.measure(copy.getProgress()) > 0);
    }

    @Test
    void missingFileMeansNothingSavedYet() throws IOException {
        assertTrue(new FileDataStore(tempFolder().resolve("none.ser")).load().isEmpty());
    }

    @Test
    void damagedFileIsReportedAndMovedAside() throws IOException {
        Path folder = tempFolder();
        Path file = folder.resolve("data.ser");
        Files.writeString(file, "this is not saved data");
        FileDataStore store = new FileDataStore(file);
        assertThrows(IOException.class, store::load);

        AppContext context = AppContext.open(store, AIConfig.simulated());
        assertNotNull(context.startupMessage());
        assertEquals(1, context.registry().getStudents().size(), "starts with the demo student");
        try (Stream<Path> files = Files.list(folder)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().endsWith(".bak")));
        }
        assertTrue(store.load().isPresent(), "fresh data was saved");
    }

    @Test
    void appContextSavesProfilesAndReopensThem() {
        MemoryDataStore store = new MemoryDataStore();
        AppContext first = AppContext.open(store, AIConfig.simulated());
        Student amira = first.createStudent("Amira", "amira@example.com", true);
        assertEquals(6, amira.getCourses().size());
        assertTrue(store.getSaveCount() >= 2);

        AppContext again = AppContext.open(store, AIConfig.simulated());
        assertEquals(2, again.registry().getStudents().size());
        assertTrue(again.registry().findByEmail("amira@example.com").isPresent());
        again.deleteStudent(again.registry().findByEmail("amira@example.com").orElseThrow());
        assertEquals(1, AppContext.open(store, AIConfig.simulated()).registry().getStudents().size());
    }

    @Test
    void resetDemoStudentRestoresTheOriginalData() {
        AppContext context = AppContext.open(new MemoryDataStore(), AIConfig.simulated());
        Student demo = context.registry().getStudents().get(0);
        demo.removeCourse(demo.getCourses().get(0));
        Student fresh = context.resetDemoStudent();
        assertEquals(6, fresh.getCourses().size());
        assertEquals(1, context.registry().getStudents().size());
        assertSame(fresh, context.student());
    }
}
