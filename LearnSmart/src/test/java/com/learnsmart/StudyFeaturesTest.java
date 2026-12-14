package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.coach.CoachMessage;
import com.learnsmart.coach.Mood;
import com.learnsmart.coach.StudyCoach;
import com.learnsmart.data.SampleData;
import com.learnsmart.focus.PomodoroListener;
import com.learnsmart.focus.PomodoroTimer;
import com.learnsmart.models.Course;
import com.learnsmart.models.Flashcard;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudySession;
import com.learnsmart.services.Achievements;
import com.learnsmart.services.ExamPlanner;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pomodoro timer, session goals, flashcards, streaks, badges, exam plan and Pip's messages. */
class StudyFeaturesTest {
    private final Student student = SampleData.createSampleStudent();
    private final LocalDate today = LocalDate.now();

    // ---------- Pomodoro ----------

    private static final class Recorder implements PomodoroListener {
        final List<Integer> focus = new ArrayList<>();
        final List<Boolean> finished = new ArrayList<>();
        int breaks;

        @Override
        public void focusDone(PomodoroTimer t, int minutes, boolean done) {
            focus.add(minutes);
            finished.add(done);
        }

        @Override
        public void breakDone(PomodoroTimer t) { breaks++; }
    }

    private static void ticks(PomodoroTimer timer, int seconds) {
        for (int i = 0; i < seconds; i++) timer.tick();
    }

    @Test
    void focusThenBreakThenFocusAgain() {
        PomodoroTimer timer = new PomodoroTimer();
        Recorder recorder = new Recorder();
        timer.addListener(recorder);
        timer.start(50, 10);
        assertEquals("Focus", timer.getStateLabel());
        assertEquals("50:00", timer.getClock());
        ticks(timer, 50 * 60);
        assertEquals(List.of(50), recorder.focus);
        assertEquals("Break", timer.getStateLabel());
        assertEquals(1, timer.getRoundsDone());
        ticks(timer, 10 * 60);
        assertEquals(1, recorder.breaks);
        assertEquals("Focus", timer.getStateLabel());
    }

    @Test
    void pausedTimerDoesNotCountDown() {
        PomodoroTimer timer = new PomodoroTimer();
        timer.start(25, 5);
        ticks(timer, 10);
        timer.pause();
        assertEquals("Paused", timer.getStateLabel());
        ticks(timer, 100);
        assertEquals("24:50", timer.getClock());
        timer.resume();
        assertEquals("Focus", timer.getStateLabel());
        timer.tick();
        assertEquals("24:49", timer.getClock());
    }

    @Test
    void stoppingEarlyCountsTheMinutesDone() {
        PomodoroTimer timer = new PomodoroTimer();
        Recorder recorder = new Recorder();
        timer.addListener(recorder);
        timer.start(50, 10);
        ticks(timer, 20 * 60 + 30);
        timer.stop();
        assertEquals(List.of(20), recorder.focus);
        assertEquals(List.of(false), recorder.finished);
        assertFalse(timer.isActive());
        // Less than a minute is not recorded.
        timer.start(50, 10);
        ticks(timer, 30);
        timer.stop();
        assertEquals(1, recorder.focus.size());
    }

    @Test
    void skippingTheBreakStartsTheNextFocus() {
        PomodoroTimer timer = new PomodoroTimer();
        timer.start(1, 10);
        ticks(timer, 60);
        assertEquals("Break", timer.getStateLabel());
        timer.skip();
        assertEquals("Focus", timer.getStateLabel());
        assertThrows(IllegalArgumentException.class, () -> timer.start(0, 10));
    }

    // ---------- session goals ----------

    @Test
    void sessionGoalIsRecordedAtTheEnd() {
        Course course = student.findCourse(4).orElseThrow();
        StudySession session = new StudySession(today, 50, course, "SQL", "Finish lecture 3");
        assertTrue(session.getGoalReached().isEmpty());
        session.setGoalReached(true);
        student.addStudySession(session);
        assertArrayEquals(new int[]{1, 1}, new Achievements().sessionGoals(student));
        StudySession noGoal = new StudySession(today, 10, course, "SQL");
        assertThrows(IllegalStateException.class, () -> noGoal.setGoalReached(true));
    }

    // ---------- flashcards ----------

    @Test
    void wrongAnswersBecomeFlashcardsOnce() {
        int before = student.getFlashcards().getCards().size();
        var quiz = student.findCourse(4).orElseThrow().getQuizzes().get(0);
        QuizAttempt attempt = quiz.evaluate(List.of("C", "true", "A", "A", "15", "B", "false", "A"));
        student.recordAttempt(attempt);
        int added = student.getFlashcards().getCards().size() - before;
        assertEquals(attempt.getMistakes().size(), added);
        student.recordAttempt(quiz.evaluate(List.of("C", "true", "A", "A", "15", "B", "false", "A")));
        assertEquals(before + added, student.getFlashcards().getCards().size(), "no duplicates");
        Flashcard card = student.getFlashcards().getCards().get(before);
        assertTrue(card.getBack().startsWith("Answer: "));
    }

    @Test
    void spacedRepetitionMovesCardsThroughTheBoxes() {
        Flashcard card = new Flashcard(student.getCourses().get(0), "Q", "A", today);
        assertTrue(card.isDue(today));
        card.review(true, today);
        assertEquals(2, card.getBox());
        assertEquals(today.plusDays(3), card.getNextReview());
        assertFalse(card.isDue(today.plusDays(2)));
        for (int i = 0; i < 5; i++) card.review(true, today);
        assertTrue(card.isMastered());
        card.review(false, today);
        assertEquals(1, card.getBox());
        assertEquals(today.plusDays(1), card.getNextReview());
    }

    @Test
    void deletingACourseDeletesItsFlashcards() {
        Course calculus = student.findCourse(2).orElseThrow();
        assertTrue(student.getFlashcards().getCards().stream().anyMatch(c -> c.getCourse() == calculus));
        student.removeCourse(calculus);
        assertTrue(student.getFlashcards().getCards().stream().noneMatch(c -> c.getCourse() == calculus));
    }

    // ---------- streak and badges ----------

    @Test
    void streakCountsConsecutiveDays() {
        Achievements a = new Achievements();
        // Sample sessions: 3, 2 and 1 days ago, and the two sample quizzes today.
        assertEquals(4, a.streak(student, today));
        Student fresh = new Student(2, "New", "new@example.com");
        Course c = new Course(1, "X", "X", "x");
        fresh.enrollInCourse(c);
        assertEquals(0, a.streak(fresh, today));
        fresh.addStudySession(new StudySession(today.minusDays(1), 30, c, "t"));
        assertEquals(1, a.streak(fresh, today), "yesterday still counts before studying today");
        fresh.addStudySession(new StudySession(today.minusDays(3), 30, c, "t"));
        assertEquals(1, a.streak(fresh, today));
    }

    @Test
    void badgesAreEarnedFromRealData() {
        Achievements a = new Achievements();
        var badges = a.badges(student, today);
        assertTrue(badges.stream().anyMatch(b -> b.name().equals("First quiz") && b.earned()));
        assertTrue(badges.stream().anyMatch(b -> b.name().equals("On a roll") && b.earned()));
        assertTrue(badges.stream().anyMatch(b -> b.name().equals("Perfect score") && !b.earned()));
        var calculus = student.findCourse(2).orElseThrow().getQuizzes().get(0);
        student.recordAttempt(calculus.evaluate(List.of("6", "F", "45", "A", "20", "B", "C", "15")));
        assertTrue(a.badges(student, today).stream().anyMatch(b -> b.name().equals("Perfect score") && b.earned()));
    }

    // ---------- exam plan ----------

    @Test
    void revisionPlanCoversEveryDayUntilTheExam() {
        Course db = student.findCourse(4).orElseThrow();
        ExamPlanner planner = new ExamPlanner();
        assertTrue(planner.plan(student, db, today).isEmpty(), "no exam date yet");
        db.setExamDate(today.plusDays(5));
        var plan = planner.plan(student, db, today);
        assertEquals(5, plan.size());
        assertEquals(today, plan.get(0).date());
        assertEquals(today.plusDays(4), plan.get(4).date());
        assertTrue(plan.get(4).tasks().get(0).startsWith("Take every quiz"));
        assertTrue(plan.stream().allMatch(d -> !d.tasks().isEmpty()));
        db.setExamDate(today.minusDays(1));
        assertTrue(planner.plan(student, db, today).isEmpty());
    }

    // ---------- Pip ----------

    @Test
    void pipRemindsAboutWhatMattersMost() {
        StudyCoach coach = new StudyCoach(() -> LocalDateTime.of(today, java.time.LocalTime.of(15, 0)));
        Course db = student.findCourse(4).orElseThrow();
        db.setExamDate(today.plusDays(2));
        List<CoachMessage> reminders = coach.reminders(student);
        assertTrue(reminders.get(0).text().contains("IT 300 exam is in 2 days"), reminders.get(0).text());
        assertEquals(Mood.WORRIED, reminders.get(0).mood());
        assertTrue(reminders.stream().anyMatch(m -> m.text().contains("flashcard")));
        assertTrue(reminders.stream().anyMatch(m -> m.text().contains("Calculus") || m.text().contains("63%")));
    }

    @Test
    void pipReactsToResultsAndTime() {
        StudyCoach late = new StudyCoach(() -> LocalDateTime.of(today, java.time.LocalTime.of(23, 30)));
        assertTrue(late.reminders(student).stream().anyMatch(m -> m.mood() == Mood.SLEEPY));
        var quiz = student.findCourse(4).orElseThrow().getQuizzes().get(0);
        assertEquals(Mood.CELEBRATING, late.afterQuiz(quiz.evaluate(
                List.of("C", "T", "B", "D", "20", "A", "T", "C"))).mood());
        assertEquals(Mood.ENCOURAGING, late.afterQuiz(quiz.evaluate(Collections.nCopies(8, ""))).mood());
        Student fresh = new Student(2, "Amira Ben Ali", "a@example.com");
        assertTrue(new StudyCoach(() -> LocalDateTime.of(today, java.time.LocalTime.of(9, 0)))
                .reminder(fresh).text().startsWith("Good morning, Amira"));
    }
}
