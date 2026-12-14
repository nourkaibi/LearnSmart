package com.learnsmart.coach;

import com.learnsmart.models.Course;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import com.learnsmart.services.Achievements;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Decides what Pip the penguin says: reminders based on the student's data
 * (exam soon, flashcards due, a weak quiz, a goal almost reached, no study today)
 * and reactions to events (a quiz result, the timer, the AI being offline).
 */
public class StudyCoach {
    public static final String NAME = "Pip";

    private final Achievements achievements = new Achievements();
    private final Supplier<LocalDateTime> clock;

    public StudyCoach() { this(LocalDateTime::now); }

    /** A fixed clock makes the messages testable. */
    public StudyCoach(Supplier<LocalDateTime> clock) { this.clock = clock; }

    /** Every reminder that applies now, most important first. */
    public List<CoachMessage> reminders(Student student) {
        LocalDateTime now = clock.get();
        LocalDate today = now.toLocalDate();
        List<CoachMessage> list = new ArrayList<>();

        for (Course course : achievements.examsWithin(student, today, 7)) {
            long days = ChronoUnit.DAYS.between(today, course.getExamDate().orElseThrow());
            list.add(CoachMessage.say(days <= 2 ? Mood.WORRIED : Mood.ENCOURAGING, days == 0
                    ? "Your " + course.getCode() + " exam is today. You've got this! Breathe and read each question twice."
                    : "Your " + course.getCode() + " exam is in " + days + (days == 1 ? " day" : " days")
                      + ". Let's follow your revision plan."));
        }
        int due = student.getFlashcards().due(today).size();
        if (due > 0)
            list.add(CoachMessage.say(Mood.ENCOURAGING, due + (due == 1 ? " flashcard is" : " flashcards are")
                    + " waiting for you. It only takes a few minutes!"));
        achievements.weakestRecent(student, 70).ifPresent(a -> list.add(CoachMessage.say(Mood.ENCOURAGING,
                String.format(Locale.ROOT, "Your last \"%s\" result was %.0f%%. Shall we practise %s together?",
                        shortTitle(a), a.getPercentage(),
                        a.getWeakTopics().isEmpty() ? "it" : a.getWeakTopics().get(0)))));
        achievements.nearestGoal(student).ifPresent(g -> {
            double percent = g.percentComplete(student.getProgress());
            if (percent >= 60)
                list.add(CoachMessage.think(Mood.HAPPY, String.format(Locale.ROOT,
                        "\"%s\" is %.0f%% done. Only %s left!", g.getDescription(), percent,
                        g.format(g.remaining(student.getProgress())))));
        });
        int streak = achievements.streak(student, today);
        boolean studied = achievements.studiedToday(student, today);
        if (streak >= 2 && !studied)
            list.add(CoachMessage.say(Mood.ENCOURAGING, "You're on a " + streak
                    + "-day streak. One session today keeps it going!"));
        else if (streak >= 2)
            list.add(CoachMessage.think(Mood.CELEBRATING, streak + " days in a row. I'm so proud of you!"));
        else if (!studied && now.getHour() >= 10)
            list.add(CoachMessage.say(Mood.ENCOURAGING,
                    "You haven't studied today yet. How about one 50-minute session with me?"));
        if (student.getCourses().stream().allMatch(c -> c.getLectures().isEmpty()) && !student.getCourses().isEmpty())
            list.add(CoachMessage.think(Mood.THINKING,
                    "Import a lecture PDF and I can summarise it and quiz you on it."));
        if (now.getHour() >= 23 || now.getHour() < 5)
            list.add(CoachMessage.say(Mood.SLEEPY, "It's late... Sleep helps your memory keep what you learned. Good night!"));
        if (list.isEmpty()) list.add(greeting(student, now));
        return list;
    }

    /** The most important reminder now. */
    public CoachMessage reminder(Student student) { return reminders(student).get(0); }

    public CoachMessage greeting(Student student, LocalDateTime now) {
        String first = student.getName().split("\\s+")[0];
        int hour = now.getHour();
        String hello = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        return CoachMessage.say(Mood.HAPPY, hello + ", " + first + "! I'm " + NAME + ". What shall we learn today?");
    }

    public CoachMessage afterQuiz(QuizAttempt attempt) {
        double p = attempt.getPercentage();
        if (p >= 99.999) return CoachMessage.say(Mood.CELEBRATING, "100%! Perfect score! Let's celebrate!");
        if (p >= 85) return CoachMessage.say(Mood.CELEBRATING, String.format(Locale.ROOT, "%.0f%%! Amazing work!", p));
        if (p >= 70) return CoachMessage.say(Mood.HAPPY, String.format(Locale.ROOT, "%.0f%%, well done! Your mistakes are now flashcards.", p));
        if (p >= 50) return CoachMessage.say(Mood.ENCOURAGING, String.format(Locale.ROOT,
                "%.0f%%. Almost there! Let's review %s together.", p, weakest(attempt)));
        return CoachMessage.say(Mood.ENCOURAGING, String.format(Locale.ROOT,
                "%.0f%%. That's okay, every mistake teaches us something. Start with %s.", p, weakest(attempt)));
    }

    public CoachMessage thinking() { return CoachMessage.think(Mood.THINKING, "Hmm, let me think about that..."); }

    public CoachMessage aiOffline(String reason) {
        return CoachMessage.say(Mood.WORRIED, "I can't reach the AI right now, so I'm using my offline notes."
                + (reason == null ? "" : " (" + reason + ")"));
    }

    public CoachMessage focusStarted(String goal) {
        return CoachMessage.say(Mood.FOCUSED, goal == null || goal.isBlank()
                ? "Let's focus! I'll stay quiet until the break."
                : "Let's focus! Today's goal: " + goal + ". I'll stay quiet until the break.");
    }

    public CoachMessage focusFinished(int minutes) {
        return CoachMessage.say(Mood.RELAXED, minutes + " minutes done! Break time: stand up, stretch and drink some water.");
    }

    public CoachMessage breakFinished() {
        return CoachMessage.say(Mood.FOCUSED, "Break's over. Ready for another round? Let's go!");
    }

    public CoachMessage goalResult(boolean reached) {
        return reached ? CoachMessage.say(Mood.CELEBRATING, "You reached your goal! I knew you could do it!")
                : CoachMessage.say(Mood.ENCOURAGING, "Not this time, and that's fine. A smaller goal next session?");
    }

    private static String weakest(QuizAttempt attempt) {
        return attempt.getWeakTopics().isEmpty() ? "the questions you missed" : attempt.getWeakTopics().get(0);
    }

    private static String shortTitle(QuizAttempt a) {
        String t = a.getQuiz().getTitle();
        return t.length() > 40 ? t.substring(0, 37) + "..." : t;
    }

}
