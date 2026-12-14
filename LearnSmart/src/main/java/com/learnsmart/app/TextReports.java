package com.learnsmart.app;

import com.learnsmart.models.AnswerRecord;
import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.StudySession;
import com.learnsmart.questions.Question;
import com.learnsmart.strategies.Recommendation;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Builds the texts that the console and the window both show. */
public final class TextReports {
    private TextReports() { }

    public static String quizResult(QuizAttempt attempt) {
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT,
                "Score: %d / %d (%.0f%%)%n", attempt.getScore(), attempt.getTotalPoints(),
                attempt.getPercentage()));
        if (attempt.getMistakes().isEmpty())
            return text.append("Excellent: every answer is correct.").toString();
        text.append("\nREVIEW YOUR MISTAKES\n");
        for (AnswerRecord record : attempt.getMistakes()) {
            text.append('\n').append(record.question().getText())
                    .append("\n  Your answer: ").append(record.givenAnswer())
                    .append("\n  Correct:     ").append(record.question().getCorrectAnswer())
                    .append("\n  Why:         ").append(record.question().getExplanation())
                    .append('\n');
        }
        return text.append("\nTopics to review: ")
                .append(String.join(", ", attempt.getWeakTopics())).toString();
    }

    /** Describes a recommendation and its resources. */
    public static String recommendation(Recommendation result) {
        StringBuilder text = new StringBuilder(result.headline())
                .append('\n').append(result.reason()).append('\n');
        if (!result.resources().isEmpty()) {
            text.append("\nRecommended resources:\n");
            result.resources().forEach(r -> text.append("- ").append(r).append('\n'));
        }
        if (result.hasPractice())
            text.append("\nSuggested practice: ").append(result.practiceTopic())
                    .append(" (").append(result.course().getCode()).append(")\n");
        return text.toString();
    }

    /** Lists the questions of a generated practice quiz. Call directly after the AI request. */
    public static String practiceQuiz(AppContext context, Quiz quiz) {
        StringBuilder text = new StringBuilder(fallbackNotice(context))
                .append("New quiz \"").append(quiz.getTitle()).append("\" with ")
                .append(quiz.getQuestions().size()).append(" questions:\n");
        int number = 1;
        for (Question question : quiz.getQuestions())
            text.append(number++).append(". [").append(question.getType()).append("] ")
                    .append(question.getText()).append('\n');
        return text.append("Take it from the quiz menu to get a score.\n")
                .append(AI_NOTICE).toString();
    }

    /** Shown with everything the AI writes for a quiz. */
    public static final String AI_NOTICE = "Note: AI can make mistakes. If an answer looks wrong, check it in your notes.";

    public static String summary(AppContext context, LearningResource resource) {
        String summary = context.ai().summarizeResource(resource);
        return fallbackNotice(context) + "SUMMARY of \"" + resource.getTitle() + "\" by "
                + answeredBy(context) + "\n" + summary;
    }

    /** Summarises a whole lecture (all its parts together). */
    public static String lectureSummary(AppContext context, com.learnsmart.models.Lecture lecture) {
        LearningResource whole = new LearningResource(1, lecture.getDisplayTitle(), lecture.getFullText(),
                lecture.getDisplayTitle(), "Lecture", com.learnsmart.models.Difficulty.INTERMEDIATE);
        return summary(context, whole);
    }

    /** Asks the AI, giving it the best matching notes as context. */
    public static String answer(AppContext context, String question) {
        List<LearningResource> notes = context.noteSearch().search(context.student(), question);
        String reply = context.ai().answerQuestion(question, notes);
        StringBuilder text = new StringBuilder(fallbackNotice(context))
                .append("Answer by ").append(answeredBy(context)).append(":\n").append(reply);
        if (!notes.isEmpty()) {
            text.append("\n\nNotes used: ");
            text.append(String.join(", ", notes.stream().map(LearningResource::getTitle).toList()));
        }
        return text.toString();
    }

    private static String answeredBy(AppContext context) {
        return context.ai().usedFallback() ? context.ai().getFallbackName() : context.ai().getName();
    }

    private static String fallbackNotice(AppContext context) {
        return context.ai().usedFallback()
                ? "(AI unavailable: " + context.ai().getLastProblem()
                  + " Answered by: " + context.ai().getFallbackName() + ".)\n\n" : "";
    }

    public static String aiStatus(AppContext context) {
        return context.provider().getName() + (context.provider().isOnline() ? "" : " - switched off");
    }

    public static String history(AppContext context) {
        var progress = context.student().getProgress();
        StringBuilder text = new StringBuilder("STUDY SESSIONS\n");
        if (progress.getSessions().isEmpty()) text.append("None yet.\n");
        progress.getSessions().stream()
                .sorted(Comparator.comparing(StudySession::getDate).reversed())
                .forEach(s -> text.append(s).append('\n'));
        text.append("\nQUIZ ATTEMPTS\n");
        if (progress.getAttempts().isEmpty()) text.append("None yet.\n");
        progress.getAttempts().forEach(a -> text.append(attemptLine(a)).append('\n'));
        return text.toString();
    }

    public static String attemptLine(QuizAttempt a) {
        return String.format(Locale.ROOT, "%s | %s | %d/%d (%.0f%%)", a.getDate(),
                a.getQuiz().getTitle(), a.getScore(), a.getTotalPoints(), a.getPercentage());
    }

    public static String goalLine(AppContext context, LearningGoal goal) {
        return goal.describe(context.student().getProgress());
    }

    public static String studySummary(AppContext context) {
        var student = context.student();
        var tracker = context.tracker();
        return String.format(Locale.ROOT, "Study time: %d min | Goals completed: %d/%d"
                        + " | Average goal progress: %.1f%%",
                tracker.totalStudyMinutes(student), tracker.completedGoals(student),
                student.getProgress().getGoals().size(), tracker.averageGoalProgress(student));
    }

    /** "75%" or "not taken". */
    public static String courseScore(AppContext context, Course course) {
        var score = context.tracker().courseScore(context.student(), course);
        return score.isPresent()
                ? String.format(Locale.ROOT, "%.0f%%", score.getAsDouble()) : "not taken";
    }
}
