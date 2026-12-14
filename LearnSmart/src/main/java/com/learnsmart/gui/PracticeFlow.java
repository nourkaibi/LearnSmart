package com.learnsmart.gui;

import com.learnsmart.app.AppContext;
import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.questions.Question;
import com.learnsmart.services.RecommendationService;
import java.awt.Component;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

/**
 * The steps of an AI practice quiz, shared by the pages: generate in the
 * background, let the student check the questions, save the quiz, offer to take it.
 */
final class PracticeFlow {
    private PracticeFlow() { }

    static void start(Component owner, Shell shell, Course course, String topic,
                      List<LearningResource> sources, Difficulty difficulty, int count,
                      Consumer<String> status, Runnable finished) {
        AppContext context = shell.context();
        status.accept("Writing " + count + " questions on " + topic + "...");
        context.setAIStatusListener(message -> SwingUtilities.invokeLater(() -> status.accept(message)));
        Widgets.inBackground(owner,
                () -> context.recommendations().generatePractice(context.student(), course, topic,
                        difficulty, count, sources),
                questions -> review(owner, shell, course, topic, questions, count),
                () -> {
                    status.accept(" ");
                    finished.run();
                });
    }

    /** Saves the questions as a quiz, reminds that AI can make mistakes, and offers to take it. */
    private static void review(Component owner, Shell shell, Course course, String topic,
                               List<Question> questions, int asked) {
        AppContext context = shell.context();
        Quiz quiz = context.recommendations().savePracticeQuiz(context.student(), course,
                RecommendationService.practiceTitle(course, topic), questions);
        shell.changed();
        String source = context.ai().usedFallback()
                ? "The AI was unavailable (" + context.ai().getLastProblem() + "),\nso "
                  + context.ai().getFallbackName() + " wrote these questions from your notes.\n\n" : "";
        String count = questions.size() < asked ? " (" + asked + " were asked for)" : "";
        if (Widgets.confirm(owner, source + "\"" + quiz.getTitle() + "\" was added to " + course.getCode()
                + " with " + quiz.getQuestions().size() + " questions" + count + ".\n\n"
                + TextReports.AI_NOTICE + "\n\nTake it now?"))
            shell.takeQuiz(course, quiz);
    }
}
