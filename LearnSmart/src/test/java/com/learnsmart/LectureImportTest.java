package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.PracticeRequest;
import com.learnsmart.ai.SimulatedAIService;
import com.learnsmart.data.LectureImporter;
import com.learnsmart.data.LectureSplitter;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.Lecture;
import com.learnsmart.models.Student;
import com.learnsmart.services.NoteSearch;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class LectureImportTest {
    private final Student student = SampleData.createSampleStudent();
    private final Course course = student.findCourse(4).orElseThrow();
    private final LectureImporter importer = new LectureImporter();

    /** Ten slides of about 900 characters each, with a title line on each. */
    private static List<String> slides() {
        List<String> pages = new ArrayList<>();
        String[] titles = {"The Relational Model", "Tables and keys", "Primary keys", "Foreign keys",
                "Relationships", "One to many", "Many to many", "Normalization", "Second normal form",
                "Third normal form"};
        for (int i = 0; i < titles.length; i++) {
            StringBuilder page = new StringBuilder(titles[i]).append("\n");
            for (int s = 0; s < 6; s++)
                page.append("Sentence ").append(s).append(" about ").append(titles[i].toLowerCase())
                        .append(" explains how relational databases store related facts in tables. ");
            page.append("\n").append(i + 1);
            pages.add(page.toString());
        }
        return pages;
    }

    @Test
    void longLectureIsSplitIntoTitledPartsWithPages() {
        var parts = LectureSplitter.split(slides());
        assertTrue(parts.size() >= 2, "split into several parts");
        assertEquals(1, parts.get(0).firstPage());
        assertEquals(10, parts.get(parts.size() - 1).lastPage());
        for (int i = 1; i < parts.size(); i++)
            assertEquals(parts.get(i - 1).lastPage() + 1, parts.get(i).firstPage(), "no page is lost");
        assertEquals("The Relational Model", parts.get(0).title());
        assertFalse(parts.get(0).text().matches("(?s).*\\n1\\n.*"), "lone page numbers are removed");
    }

    @Test
    void shortLectureStaysOnePart() {
        var parts = LectureSplitter.split(List.of("Intro\nA short page about SQL joins and keys.", "More text here."));
        assertEquals(1, parts.size());
        assertEquals("pages 1-2", parts.get(0).pages());
    }

    @Test
    void numberAndTitleAreProposedFromTheFile() {
        assertEquals(3, LectureSplitter.numberIn("Lecture 03 - SQL.pdf"));
        assertEquals(5, LectureSplitter.numberIn("chap5_normalization.pdf"));
        assertEquals(0, LectureSplitter.numberIn("slides.pdf"));
        var preview = importer.preview(course, slides(), "Lecture 2.pdf");
        assertEquals(2, preview.number());
        assertEquals("The Relational Model", preview.title());
        var none = importer.preview(course, slides(), "slides.pdf");
        assertEquals(1, none.number(), "next free number");
    }

    @Test
    void importedLectureHasNumberedTitleAndPartsInTheCourse() {
        var preview = importer.preview(course, slides(), "Lecture 2.pdf");
        Lecture lecture = importer.importLecture(student, course, preview, 2, "The Relational Model");
        assertEquals("Lecture 2: The Relational Model", lecture.getDisplayTitle());
        assertEquals(preview.parts().size(), lecture.getParts().size());
        assertTrue(lecture.getParts().get(0).getTitle().startsWith("Part 1 - "));
        assertTrue(lecture.getParts().get(0).getResourceType().contains("pages 1-"));
        assertTrue(course.getResources().containsAll(lecture.getParts()));
        assertEquals(lecture.getDisplayTitle(), lecture.getParts().get(0).getTopic());
        assertFalse(new NoteSearch().search(student, "normalization third normal form").isEmpty());
        // The same number cannot be used twice.
        assertThrows(IllegalArgumentException.class,
                () -> importer.importLecture(student, course, preview, 2, "Again"));
    }

    @Test
    void lecturesCanBeRenamedAndDeletedWithTheirParts() {
        var preview = importer.preview(course, slides(), "x.pdf");
        Lecture lecture = importer.importLecture(student, course, preview, 1, "Relational model");
        int notes = course.getResources().size();
        course.renameLecture(lecture, 4, "Keys");
        assertEquals("Lecture 4: Keys", lecture.getParts().get(0).getTopic());
        course.removeResource(lecture.getParts().get(0));
        assertEquals(notes - 1, course.getResources().size());
        assertTrue(course.removeLecture(lecture));
        assertEquals(4, course.getResources().size(), "only the sample notes remain");
        assertTrue(course.getLectures().isEmpty());
    }

    @Test
    void practiceCanUseOneLectureOnly() {
        Lecture lecture = importer.importLecture(student, course,
                importer.preview(course, slides(), "x.pdf"), 1, "Relational model");
        List<com.learnsmart.models.LearningResource> library = student.getCourses().stream()
                .flatMap(c -> c.getResources().stream()).toList();
        var request = new PracticeRequest(lecture.getDisplayTitle(), Difficulty.BEGINNER, 6, library,
                lecture.getParts());
        assertEquals(lecture.getParts(), request.topicNotes());
        var questions = new SimulatedAIService(new Random(3)).generateQuestions(request);
        assertEquals(6, questions.size());
        assertTrue(questions.stream().allMatch(q -> q.getTopic().equals(lecture.getDisplayTitle())));
    }

    @Test
    void emptyOrScannedFilesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> importer.preview(course, List.of("", " 1 ", ""), "scan.pdf"));
    }

    @Test
    void textFilesCanBeImported() throws IOException {
        Path file = Files.createTempFile("Lecture 7 ", ".txt");
        Files.writeString(file, String.join("\n\n", slides()));
        var preview = importer.preview(course, file);
        assertEquals(7, preview.number());
        assertTrue(preview.parts().size() >= 1);
        assertThrows(IllegalArgumentException.class,
                () -> importer.preview(course, Path.of("slides.docx")));
    }
}
