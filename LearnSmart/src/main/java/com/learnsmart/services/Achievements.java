package com.learnsmart.services;

import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudySession;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Study streak and badges, calculated from the recorded data (nothing extra is stored). */
public class Achievements {

    /** A badge and whether the student has earned it. */
    public record Badge(String name, String description, boolean earned) { }

    /** Days on which the student studied or took a quiz. */
    public Set<LocalDate> activeDays(Student student) {
        Set<LocalDate> days = new TreeSet<>();
        student.getProgress().getSessions().forEach(s -> days.add(s.getDate()));
        student.getProgress().getAttempts().forEach(a -> days.add(a.getDate()));
        return days;
    }

    /**
     * Consecutive active days ending today, or yesterday if nothing was done
     * yet today (so the streak is not lost before the day is over).
     */
    public int streak(Student student, LocalDate today) {
        Set<LocalDate> days = activeDays(student);
        LocalDate day = days.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (days.contains(day)) {
            count++;
            day = day.minusDays(1);
        }
        return count;
    }

    public boolean studiedToday(Student student, LocalDate today) {
        return activeDays(student).contains(today);
    }

    public int minutesOn(Student student, LocalDate day) {
        return student.getProgress().getSessions().stream().filter(s -> s.getDate().equals(day))
                .mapToInt(StudySession::getDurationMinutes).sum();
    }

    /** Sessions that had a goal, and how many of them reached it. */
    public int[] sessionGoals(Student student) {
        int withGoal = 0;
        int reached = 0;
        for (StudySession s : student.getProgress().getSessions()) {
            if (s.getGoalReached().isEmpty()) continue;
            withGoal++;
            if (s.getGoalReached().get()) reached++;
        }
        return new int[]{reached, withGoal};
    }

    public List<Badge> badges(Student student, LocalDate today) {
        var progress = student.getProgress();
        int minutes = progress.getSessions().stream().mapToInt(StudySession::getDurationMinutes).sum();
        int longest = longestStreak(student);
        boolean perfect = progress.getAttempts().stream().anyMatch(a -> a.getPercentage() >= 99.999);
        boolean goalDone = progress.getGoals().stream().anyMatch(g -> g.isCompleted(progress));
        boolean lecture = student.getCourses().stream().anyMatch(c -> !c.getLectures().isEmpty());
        boolean map = student.getCourses().stream().anyMatch(c -> !c.getMindMaps().isEmpty());
        return List.of(
                new Badge("First quiz", "Take a quiz", !progress.getAttempts().isEmpty()),
                new Badge("Perfect score", "Get 100% on a quiz", perfect),
                new Badge("On a roll", "Study 3 days in a row", longest >= 3),
                new Badge("Unstoppable", "Study 7 days in a row", longest >= 7),
                new Badge("10 hours", "Study for 10 hours in total", minutes >= 600),
                new Badge("Goal getter", "Complete a learning goal", goalDone),
                new Badge("Focused", "Reach the goal of a study session", sessionGoals(student)[0] > 0),
                new Badge("Memory master", "Master 10 flashcards", student.getFlashcards().mastered() >= 10),
                new Badge("Librarian", "Import a lecture", lecture),
                new Badge("Mind mapper", "Make a mind map", map));
    }

    int longestStreak(Student student) {
        int best = 0;
        int current = 0;
        LocalDate previous = null;
        for (LocalDate day : activeDays(student)) {
            current = previous != null && previous.plusDays(1).equals(day) ? current + 1 : 1;
            best = Math.max(best, current);
            previous = day;
        }
        return best;
    }

    /** Courses whose exam is between today and the given number of days. */
    public List<Course> examsWithin(Student student, LocalDate today, int days) {
        return student.getCourses().stream()
                .filter(c -> c.getExamDate().map(d -> !d.isBefore(today) && !d.isAfter(today.plusDays(days)))
                        .orElse(false))
                .sorted((a, b) -> a.getExamDate().get().compareTo(b.getExamDate().get()))
                .toList();
    }

    /** The lowest latest quiz result, if one is below the pass mark. */
    public java.util.Optional<QuizAttempt> weakestRecent(Student student, double passMark) {
        return student.getCourses().stream().flatMap(c -> c.getQuizzes().stream())
                .map(q -> student.getProgress().latestAttempt(q)).flatMap(java.util.Optional::stream)
                .filter(a -> a.getPercentage() < passMark)
                .min((a, b) -> Double.compare(a.getPercentage(), b.getPercentage()));
    }

    /** The unfinished goal closest to completion. */
    public java.util.Optional<LearningGoal> nearestGoal(Student student) {
        var progress = student.getProgress();
        return progress.getGoals().stream().filter(g -> !g.isCompleted(progress))
                .max((a, b) -> Double.compare(a.percentComplete(progress), b.percentComplete(progress)));
    }
}
