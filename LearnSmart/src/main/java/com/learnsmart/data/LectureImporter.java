package com.learnsmart.data;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Lecture;
import com.learnsmart.models.Student;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Turns a PDF or text file into a numbered lecture made of titled parts. */
public class LectureImporter {
    /** Below this many characters a PDF is probably scanned images without text. */
    private static final int MIN_TEXT = 80;

    /** What the user can still change before importing: number and title. */
    public record Preview(int number, String title, List<LectureSplitter.Part> parts, String fileName) { }

    /** Reads the file and proposes a number, a title and the parts. Nothing is added yet. */
    public Preview preview(Course course, Path file) throws IOException {
        return preview(course, DocumentReader.forFile(file).readPages(file),
                file.getFileName().toString());
    }

    public Preview preview(Course course, List<String> pages, String fileName) {
        int textLength = pages.stream().mapToInt(p -> LectureSplitter.clean(p).length()).sum();
        if (textLength < MIN_TEXT)
            throw new IllegalArgumentException("No text was found in this file. If it is a scanned"
                    + " PDF (pictures of pages), export the slides as a PDF with text instead.");
        int number = LectureSplitter.numberIn(fileName);
        if (number < 1 || course.findLecture(number).isPresent()) number = course.nextLectureNumber();
        return new Preview(number, LectureSplitter.lectureTitle(pages, fileName),
                LectureSplitter.split(pages), fileName);
    }

    /** Adds the lecture to the course with the number and title the user confirmed. */
    public Lecture importLecture(Student student, Course course, Preview preview, int number, String title) {
        if (!student.getCourses().contains(course))
            throw new IllegalArgumentException("Choose one of your courses.");
        Lecture lecture = new Lecture(number, title, preview.fileName());
        List<LearningResource> parts = new ArrayList<>();
        int id = student.nextResourceId();
        int index = 1;
        for (LectureSplitter.Part part : preview.parts()) {
            String partTitle = preview.parts().size() == 1 ? title
                    : "Part " + index + " - " + part.title();
            parts.add(new LearningResource(id++, partTitle, part.text(), lecture.getDisplayTitle(),
                    "Lecture, " + part.pages(), Difficulty.INTERMEDIATE));
            index++;
        }
        course.addLecture(lecture, parts);
        return lecture;
    }
}
