package com.learnsmart.services;

import com.learnsmart.models.Course;
import com.learnsmart.models.Lecture;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.models.Student;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A simple revision plan until an exam: the lectures (or topics) are shared out
 * over the days left, weak topics first, and the last day is for a full practice.
 */
public class ExamPlanner {

    /** What to do on one day. */
    public record Day(LocalDate date, List<String> tasks) { }

    public long daysLeft(Course course, LocalDate today) {
        return course.getExamDate().map(d -> ChronoUnit.DAYS.between(today, d)).orElse(-1L);
    }

    public List<Day> plan(Student student, Course course, LocalDate today) {
        long left = daysLeft(course, today);
        if (left < 1) return List.of();
        List<String> items = new ArrayList<>(subjects(student, course));
        List<Day> days = new ArrayList<>();
        int studyDays = (int) Math.max(1, left - 1); // keep the day before the exam for a full practice
        if (left == 1) studyDays = 0;
        for (int d = 0; d < studyDays; d++) {
            int from = (int) Math.round((double) d * items.size() / studyDays);
            int to = (int) Math.round((double) (d + 1) * items.size() / studyDays);
            List<String> tasks = new ArrayList<>();
            items.subList(from, to).forEach(item -> tasks.add("Review " + item));
            if (tasks.isEmpty()) tasks.add("Review your flashcards and your weakest topic");
            days.add(new Day(today.plusDays(d), tasks));
        }
        days.add(new Day(today.plusDays(Math.max(0, left - 1)),
                List.of("Take every quiz of " + course.getCode() + " again", "Review all your flashcards")));
        return days;
    }

    /** Weak topics first, then every lecture, then the other topics. */
    private Set<String> subjects(Student student, Course course) {
        Set<String> items = new LinkedHashSet<>();
        course.getQuizzes().forEach(q -> student.getProgress().latestAttempt(q)
                .map(QuizAttempt::getWeakTopics).orElse(List.of()).forEach(items::add));
        course.getLectures().stream().map(Lecture::getDisplayTitle).forEach(items::add);
        if (course.getLectures().isEmpty()) items.addAll(course.getTopics());
        return items;
    }
}
