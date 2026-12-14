package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.data.CourseExporter;
import com.learnsmart.data.CourseImporter;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.Student;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class CourseImporterTest {
    private final CourseImporter importer = new CourseImporter();
    private final Student student = SampleData.createSampleStudent();

    @Test
    void importsTheExampleFilesWithQuizzesThatCanBeTaken() throws IOException {
        Course marketing = importer.importFile(student,
                Path.of("examples", "marketing-course.txt")).get(0);
        Course statistics = importer.importFile(student,
                Path.of("examples", "statistics-course.txt")).get(0);
        assertEquals(8, student.getCourses().size());
        assertEquals(7, marketing.getCourseId());
        assertEquals(8, statistics.getCourseId());
        var attempt = statistics.getQuizzes().get(0)
                .evaluate(List.of("8", "5", "B", "false"));
        assertEquals(100.0, attempt.getPercentage(), 0.001);
        assertTrue(student.recordAttempt(attempt));
    }

    @Test
    void importedResourcesGetUniqueIds() {
        importer.importLines(student, List.of(
                "COURSE|A|First|d", "NOTE|t|one|text",
                "COURSE|B|Second|d", "NOTE|t|two|text"));
        List<Integer> ids = student.getCourses().stream()
                .flatMap(c -> c.getResources().stream())
                .map(r -> r.getResourceId()).toList();
        assertEquals(ids.size(), ids.stream().distinct().count());
    }

    @Test
    void oneBadLineImportsNothingAndNamesTheLine() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> importer.importLines(student, List.of(
                        "COURSE|A|First|d", "TF|t|question|maybe|why")));
        assertTrue(error.getMessage().startsWith("Line 2"));
        assertEquals(6, student.getCourses().size());
    }

    @Test
    void invalidFilesAreRejected() {
        List<List<String>> files = List.of(
                List.of(),
                List.of("NOTE|t|title|text"),
                List.of("COURSE|A|First"),
                List.of("COURSE|IT 320|Duplicate code|d"),
                List.of("COURSE|A|First|d", "COURSE|a|Again|d"),
                List.of("COURSE|A|First|d", "MCQ|t|q|x;y|C|why"),
                List.of("COURSE|A|First|d", "NUM|t|q|abc|why"),
                List.of("COURSE|A|First|d", "ESSAY|t|q|why"));
        for (List<String> lines : files)
            assertThrows(IllegalArgumentException.class,
                    () -> importer.importLines(student, lines), lines.toString());
        assertEquals(6, student.getCourses().size());
    }

    @Test
    void ignoresCommentsBlankLinesAndByteOrderMark() {
        Student empty = new Student(2, "New", "new@example.com");
        importer.importLines(empty, List.of("﻿COURSE|A|First|d", "", "# note"));
        assertEquals(1, empty.getCourses().size());
    }

    @Test
    void quizLinesCreateSeveralQuizzesInOneCourse() {
        Student empty = new Student(2, "New", "new@example.com");
        Course course = importer.importLines(empty, List.of(
                "COURSE|A|First|d", "NOTE|t|note|text",
                "QUIZ|Week 1", "TF|t|One|true|why",
                "QUIZ|Week 2", "TF|t|Two|false|why", "NUM|t|Three|3|why")).get(0);
        assertEquals(2, course.getQuizzes().size());
        assertEquals("Week 2", course.getQuizzes().get(1).getTitle());
        assertEquals(2, course.getQuizzes().get(1).getQuestions().size());
        assertNotEquals(course.getQuizzes().get(0).getQuizId(), course.getQuizzes().get(1).getQuizId());
    }

    @Test
    void emptyQuizIsRejected() {
        Student empty = new Student(2, "New", "new@example.com");
        assertThrows(IllegalArgumentException.class, () -> importer.importLines(empty,
                List.of("COURSE|A|First|d", "QUIZ|Nothing in it")));
        assertTrue(empty.getCourses().isEmpty());
    }

    @Test
    void exportedCourseCanBeImportedAgain() {
        Course oop = student.findCourse(5).orElseThrow();
        List<String> lines = new CourseExporter().toLines(oop).stream()
                .map(l -> l.replace("COURSE|IT 320|", "COURSE|IT 320 COPY|")).toList();
        Student other = new Student(2, "New", "new@example.com");
        Course copy = importer.importLines(other, lines).get(0);
        assertEquals(oop.getResources().size(), copy.getResources().size());
        assertEquals(oop.getQuizzes().size(), copy.getQuizzes().size());
        for (int i = 0; i < oop.getQuizzes().size(); i++) {
            var original = oop.getQuizzes().get(i).getQuestions();
            var imported = copy.getQuizzes().get(i).getQuestions();
            assertEquals(original.size(), imported.size());
            for (int q = 0; q < original.size(); q++)
                assertEquals(original.get(q).toDraft(), imported.get(q).toDraft());
        }
    }
}
