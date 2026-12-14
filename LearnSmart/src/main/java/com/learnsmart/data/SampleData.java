package com.learnsmart.data;

import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.ScoreGoal;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudyTimeGoal;
import com.learnsmart.models.StudySession;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionDraft;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A demonstration student enrolled in the six courses, with goals, study
 * sessions and two real quiz results, so every number on the dashboard has a source.
 */
public final class SampleData {
    public static final String DEMO_EMAIL = "student@example.com";

    private SampleData() { }

    public static Student createSampleStudent() { return createSampleStudent(1); }

    public static Student createSampleStudent(int id) {
        Student student = new Student(id, "TBS Demo Student", DEMO_EMAIL);
        CourseCatalog.createCourses().forEach(student::enrollInCourse);

        Course calculus = student.findCourse(2).orElseThrow();
        Course supplyChain = student.findCourse(3).orElseThrow();
        Course intelligence = student.findCourse(4).orElseThrow();
        Course oop = student.findCourse(5).orElseThrow();

        student.addLearningGoal(new ScoreGoal("Reach 80% in Calculus", calculus, 80));
        student.addLearningGoal(new ScoreGoal("Reach 85% in Business Intelligence", intelligence, 85));
        student.addLearningGoal(new ScoreGoal("Reach 90% in OOP", oop, 90));
        student.addLearningGoal(new StudyTimeGoal("Study Supply Chain for 2 hours", supplyChain, 120));

        student.addStudySession(new StudySession(LocalDate.now().minusDays(3), 30, supplyChain, "Forecasting"));
        student.addStudySession(new StudySession(LocalDate.now().minusDays(2), 90, oop, "Polymorphism"));
        student.addStudySession(new StudySession(LocalDate.now().minusDays(1), 60, intelligence, "SQL"));

        // Earlier quiz results: 5 of 8 right in Calculus, 6 of 8 right in OOP.
        Quiz calculusQuiz = calculus.getQuizzes().get(0);
        student.recordAttempt(calculusQuiz.evaluate(answers(calculusQuiz, 5)));
        Quiz oopQuiz = oop.getQuizzes().get(0);
        student.recordAttempt(oopQuiz.evaluate(answers(oopQuiz, 6)));
        return student;
    }

    /** Correct answers for the first questions and wrong answers for the rest. */
    static List<String> answers(Quiz quiz, int correctCount) {
        List<String> answers = new ArrayList<>();
        for (Question question : quiz.getQuestions()) {
            QuestionDraft draft = question.toDraft();
            answers.add(answers.size() < correctCount ? draft.answer() : wrongAnswer(draft));
        }
        return answers;
    }

    private static String wrongAnswer(QuestionDraft draft) {
        return switch (draft.type()) {
            case MULTIPLE_CHOICE -> String.valueOf((char) ('A'
                    + (draft.answer().toUpperCase().charAt(0) - 'A' + 1) % draft.options().size()));
            case TRUE_FALSE -> String.valueOf(!Boolean.parseBoolean(draft.answer()));
            case NUMERIC -> String.valueOf(Double.parseDouble(draft.answer()) + 1);
        };
    }
}
