package com.learnsmart.data;

import com.learnsmart.models.Course;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.questions.Question;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Writes a course in the format that CourseImporter reads, for sharing with classmates. */
public class CourseExporter {

    public List<String> toLines(Course course) {
        List<String> lines = new ArrayList<>();
        lines.add("# Exported from LearnSmart");
        lines.add("COURSE|" + QuestionLines.clean(course.getCode()) + "|"
                + QuestionLines.clean(course.getName()) + "|" + QuestionLines.clean(course.getDescription()));
        for (LearningResource r : course.getResources())
            lines.add("NOTE|" + QuestionLines.clean(r.getTopic()) + "|"
                    + QuestionLines.clean(r.getTitle()) + "|" + QuestionLines.clean(r.getContent()));
        for (Quiz quiz : course.getQuizzes()) {
            if (quiz.getQuestions().isEmpty()) continue;
            lines.add("QUIZ|" + QuestionLines.clean(quiz.getTitle()));
            for (Question question : quiz.getQuestions())
                lines.add(QuestionLines.format(question.toDraft()));
        }
        return lines;
    }

    public void export(Course course, Path file) throws IOException {
        Files.write(file, toLines(course), StandardCharsets.UTF_8);
    }
}
