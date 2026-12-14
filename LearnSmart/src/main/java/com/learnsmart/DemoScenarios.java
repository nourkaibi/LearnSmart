package com.learnsmart;

import com.learnsmart.app.AppContext;
import com.learnsmart.app.TextReports;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudentRegistry;
import com.learnsmart.models.StudySession;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionDraft;
import com.learnsmart.questions.QuestionType;
import com.learnsmart.storage.FileDataStore;
import com.learnsmart.strategies.GoalBasedStrategy;
import com.learnsmart.strategies.Recommendation;
import com.learnsmart.strategies.RecommendationStrategy;
import com.learnsmart.strategies.WeaknessBasedStrategy;
import com.learnsmart.ui.Console;
import com.learnsmart.ui.ProgressScreen;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/**
 * Five scripted use cases for the presentation. No typing needed, nothing is
 * written to your real data file, and the simulated AI is used.
 */
public final class DemoScenarios {
    private DemoScenarios() { }

    public static void main(String[] args) { run(System.out); }

    public static void run(PrintStream out) {
        Console console = new Console(new Scanner(""), out);
        Student student = SampleData.createSampleStudent();
        AppContext context = new AppContext(student);
        ProgressScreen progress = new ProgressScreen(console, context);

        console.print("\n######## SCENARIO 1: study session, goals and progress ########");
        Course supplyChain = student.findCourse(3).orElseThrow();
        student.addStudySession(new StudySession(LocalDate.now(), 45, supplyChain, "Inventory"));
        console.print("Recorded 45 minutes of " + supplyChain.getName() + ". Total: "
                + context.tracker().totalStudyMinutes(student) + " min.");
        progress.showDashboard();
        recommend(console, context, new GoalBasedStrategy());

        console.print("\n######## SCENARIO 2: weak database quiz -> resources and AI practice ########");
        Quiz quiz = student.findCourse(4).orElseThrow().getQuizzes().get(0);
        // Answers for the eight questions in quiz order: only the first two are correct.
        QuizAttempt attempt = quiz.evaluate(List.of("C", "true", "A", "A", "15", "B", "false", "A"));
        student.recordAttempt(attempt);
        console.print("Score on " + quiz.getTitle() + ": " + attempt.getScore() + "/"
                + attempt.getTotalPoints());
        Recommendation weak = recommend(console, context, new WeaknessBasedStrategy());
        Quiz practice = context.recommendations().practiceFor(student, weak).orElseThrow();
        console.print(TextReports.practiceQuiz(context, practice));
        QuizAttempt practiceResult = practice.evaluate(correctAnswers(practice));
        student.recordAttempt(practiceResult);
        console.print("The student takes the practice quiz: "
                + TextReports.attemptLine(practiceResult));

        console.print("\n######## SCENARIO 3: AI service unavailable ########");
        context.provider().setOnline(false);
        Quiz offline = context.recommendations().practiceFor(student, weak).orElseThrow();
        console.print(TextReports.practiceQuiz(context, offline));
        console.print("\n" + TextReports.summary(context, supplyChain.getResources().get(0)));
        context.provider().setOnline(true);
        console.print("\nAI back online:");
        console.print(TextReports.summary(context, supplyChain.getResources().get(0)));

        console.print("\n######## SCENARIO 4: create a quiz, take it shuffled, save and reload ########");
        Course oop = student.findCourse(5).orElseThrow();
        Quiz own = new Quiz(student.nextQuizId(), "My revision quiz");
        own.addQuestion(QuestionDraft.of(QuestionType.TRUE_FALSE, "Interfaces",
                "An interface can be instantiated with new.", List.of(), "false",
                "Only classes that implement it can be instantiated.").build());
        own.addQuestion(QuestionDraft.of(QuestionType.MULTIPLE_CHOICE, "Inheritance",
                "Which keyword creates a subclass?", List.of("implements", "extends", "super"),
                "B", "A subclass extends its superclass.").build());
        own.addQuestion(QuestionDraft.of(QuestionType.NUMERIC, "Polymorphism",
                "How many direct superclasses can a Java class have?", List.of(), "1",
                "Java has single inheritance of classes.").build());
        oop.addQuiz(own);
        console.print("Created \"" + own.getTitle() + "\" in " + oop.getCode() + " with "
                + own.getQuestions().size() + " questions. Course now has "
                + oop.getQuizzes().size() + " quizzes.");
        List<Question> order = own.shuffledQuestions(new Random(2));
        console.print("Original order: " + own.getQuestions().stream().map(Question::getTopic).toList());
        console.print("Shuffled order: " + order.stream().map(Question::getTopic).toList());
        QuizAttempt ownResult = own.evaluate(order,
                order.stream().map(q -> q.toDraft().answer()).toList());
        student.recordAttempt(ownResult);
        console.print("Result: " + TextReports.attemptLine(ownResult));
        saveAndReload(console, context);

        console.print("\n######## SCENARIO 5: real courses, a lecture, a mind map, flashcards and a focus session ########");
        Student amira = new Student(2, "Amira", "amira@example.com");
        var catalog = context.catalog();
        var tbs = catalog.getProgrammes().get(0);
        var choice = new com.learnsmart.catalog.ProgrammeChoice("TBS", 3, 1, "IT", "BA");
        var added = catalog.addCourses(amira, tbs, choice, tbs.coursesFor(choice));
        console.print("Programme " + tbs.describe(choice) + ": added "
                + added.stream().map(Course::getCode).toList());
        Course it300 = added.get(0);
        List<String> pages = List.of(
                "Lecture 1: Data Warehousing\nA data warehouse stores integrated, historical data for analysis."
                        + " It is separate from the operational databases used every day.",
                "Star schema\nA star schema has a fact table with measures in the centre."
                        + " Dimension tables such as Date, Product and Store describe the facts.",
                "ETL\nExtract, transform and load moves data from the sources into the warehouse."
                        + " Cleaning and matching the data happens in the transform step.");
        var preview = context.lectureImporter().preview(it300, pages, "Lecture 1.pdf");
        var lecture = context.lectureImporter().importLecture(amira, it300, preview,
                preview.number(), preview.title());
        console.print("Imported " + lecture.getDisplayTitle() + " with " + lecture.getParts().size() + " part(s).");
        var map = context.ai().generateMindMap(lecture.getDisplayTitle(), lecture.getFullText());
        console.print("Mind map: " + map.getText() + " -> "
                + map.getChildren().stream().map(com.learnsmart.models.MindMapNode::getText).toList());
        var timer = new com.learnsmart.focus.PomodoroTimer();
        timer.addListener(new com.learnsmart.focus.PomodoroListener() {
            @Override
            public void focusDone(com.learnsmart.focus.PomodoroTimer t, int minutes, boolean finished) {
                amira.addStudySession(new StudySession(LocalDate.now(), minutes, it300, lecture.getDisplayTitle(),
                        "Understand the star schema"));
            }
        });
        timer.start(50, 10);
        for (int second = 0; second < 50 * 60; second++) timer.tick();
        amira.getProgress().getSessions().get(0).setGoalReached(true);
        console.print("Focus block finished: " + amira.getProgress().getSessions().get(0)
                + ". Timer now: " + timer.getStateLabel() + " " + timer.getClock());
        int cards = student.getFlashcards().due(LocalDate.now()).size();
        console.print("Flashcards made from the demo student's mistakes and due today: " + cards);
        var coach = new com.learnsmart.coach.StudyCoach();
        console.print("Pip says: " + coach.reminder(student).text());
    }

    private static Recommendation recommend(Console console, AppContext context,
                                            RecommendationStrategy strategy) {
        context.recommendations().setStrategy(strategy);
        Recommendation result = context.recommendations().recommend(context.student());
        console.title("RECOMMENDATION");
        console.print(TextReports.recommendation(result));
        return result;
    }

    private static List<String> correctAnswers(Quiz quiz) {
        return quiz.getQuestions().stream().map(q -> q.toDraft().answer()).toList();
    }

    /** Saves the registry to a temporary file, reads it back and compares. */
    private static void saveAndReload(Console console, AppContext context) {
        try {
            Path file = Files.createTempFile("learnsmart-demo", ".ser");
            FileDataStore store = new FileDataStore(file);
            store.save(context.registry());
            StudentRegistry loaded = store.load().orElseThrow();
            Student copy = loaded.getStudents().get(0);
            console.print("Saved and reloaded: " + copy.getName() + ", "
                    + copy.getCourses().size() + " courses, "
                    + copy.getProgress().getAttempts().size() + " quiz results, "
                    + copy.getProgress().getGoals().size() + " goals.");
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            console.print("Saving failed: " + ex.getMessage());
        }
    }
}
