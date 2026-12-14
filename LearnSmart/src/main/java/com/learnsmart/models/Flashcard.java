package com.learnsmart.models;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * A question to remember, reviewed with spaced repetition (Leitner boxes):
 * each time it is known it moves to the next box and comes back later.
 */
public class Flashcard implements Serializable {
    private static final long serialVersionUID = 2L;
    /** Days until the next review for boxes 1 to 5. */
    static final int[] INTERVALS = {1, 3, 7, 14, 30};
    public static final int TOP_BOX = INTERVALS.length;

    private final Course course;
    private final String front;
    private final String back;
    private int box = 1;
    private LocalDate nextReview;

    public Flashcard(Course course, String front, String back, LocalDate firstReview) {
        this.course = Validate.required(course, "Course");
        this.front = Validate.text(front, "Front");
        this.back = Validate.text(back, "Back");
        this.nextReview = Validate.required(firstReview, "Date");
    }

    public Course getCourse() { return course; }
    public String getFront() { return front; }
    public String getBack() { return back; }
    public int getBox() { return box; }
    public LocalDate getNextReview() { return nextReview; }

    public boolean isDue(LocalDate today) { return !nextReview.isAfter(today); }

    public boolean isMastered() { return box == TOP_BOX; }

    /** Known: next box and a longer wait. Not known: back to box 1, again tomorrow. */
    public void review(boolean known, LocalDate today) {
        box = known ? Math.min(TOP_BOX, box + 1) : 1;
        nextReview = today.plusDays(known ? INTERVALS[box - 1] : 1);
    }
}
