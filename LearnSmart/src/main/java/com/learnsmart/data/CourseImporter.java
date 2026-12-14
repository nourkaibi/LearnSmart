package com.learnsmart.data;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.Student;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Reads courses from a text file. One item per line, fields separated by "|":
 * <pre>
 * COURSE|code|name|description
 * NOTE|topic|title|content
 * QUIZ|title                     (optional: starts a new quiz in the course)
 * MCQ|topic|question|option 1;option 2;option 3|correct letter|explanation
 * TF|topic|question|true or false|explanation
 * NUM|topic|question|number|explanation
 * </pre>
 * Empty lines and lines starting with # are ignored. If any line is wrong,
 * nothing is imported.
 */
public class CourseImporter {

    /** Reads the file and enrols the student in its courses. */
    public List<Course> importFile(Student student, Path file) throws IOException {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (MalformedInputException ex) {
            throw new IllegalArgumentException("Save the file as UTF-8 text and try again.");
        }
        return importLines(student, lines);
    }

    public List<Course> importLines(Student student, List<String> lines) {
        List<Course> imported = new ArrayList<>();
        Course course = null;
        Quiz quiz = null;
        int courseId = 0;
        int resourceId = student.nextResourceId();
        int quizId = student.nextQuizId();

        for (int number = 1; number <= lines.size(); number++) {
            String line = lines.get(number - 1).replace("﻿", "").trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] f = QuestionLines.fields(line);
            String type = f[0].toUpperCase(Locale.ROOT);
            try {
                if (type.equals("COURSE")) {
                    QuestionLines.expect(f, 4);
                    rejectDuplicate(student, imported, f[1]);
                    courseId = nextId(student, courseId);
                    course = new Course(courseId, f[1], f[2], f[3]);
                    quiz = null;
                    imported.add(course);
                    continue;
                }
                if (course == null)
                    throw new IllegalArgumentException("A COURSE line must come first.");
                switch (type) {
                    case "NOTE" -> {
                        QuestionLines.expect(f, 4);
                        course.addResource(new LearningResource(resourceId++, f[2], f[3], f[1],
                                "Imported note", Difficulty.INTERMEDIATE));
                    }
                    case "QUIZ" -> {
                        QuestionLines.expect(f, 2);
                        quiz = new Quiz(quizId++, f[1]);
                        course.addQuiz(quiz);
                    }
                    default -> {
                        if (!QuestionLines.isQuestionLine(line))
                            throw new IllegalArgumentException("Unknown line type \"" + f[0] + "\".");
                        var question = QuestionLines.parse(line).build();
                        if (quiz == null) {
                            quiz = new Quiz(quizId++, course.getName() + " Quiz");
                            course.addQuiz(quiz);
                        }
                        quiz.addQuestion(question);
                    }
                }
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Line " + number + ": " + ex.getMessage());
            }
        }
        if (imported.isEmpty())
            throw new IllegalArgumentException("The file contains no COURSE line.");
        for (Course c : imported)
            if (c.getQuizzes().stream().anyMatch(q -> q.getQuestions().isEmpty()))
                throw new IllegalArgumentException("Course " + c.getCode() + " has a quiz without questions.");
        // Enrol only after the whole file has been read successfully.
        imported.forEach(student::enrollInCourse);
        return imported;
    }

    private static void rejectDuplicate(Student student, List<Course> imported, String code) {
        boolean exists = Stream.concat(student.getCourses().stream(), imported.stream())
                .anyMatch(c -> c.getCode().equalsIgnoreCase(code));
        if (exists)
            throw new IllegalArgumentException("A course with code " + code + " already exists.");
    }

    private static int nextId(Student student, int previous) {
        int id = previous + 1;
        while (student.findCourse(id).isPresent()) id++;
        return id;
    }
}
