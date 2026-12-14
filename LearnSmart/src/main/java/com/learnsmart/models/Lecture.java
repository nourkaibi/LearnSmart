package com.learnsmart.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One lecture or chapter of a course, usually imported from a PDF. It is made
 * of titled parts; each part is a LearningResource, so search, recommendations
 * and the AI work with lectures like with any other note.
 */
public class Lecture implements Serializable {
    private static final long serialVersionUID = 2L;

    private int number;
    private String title;
    private final String sourceFile;
    private final List<LearningResource> parts = new ArrayList<>();

    public Lecture(int number, String title, String sourceFile) {
        rename(number, title);
        this.sourceFile = sourceFile == null ? "" : sourceFile;
    }

    public int getNumber() { return number; }
    public String getTitle() { return title; }
    public String getSourceFile() { return sourceFile; }
    public List<LearningResource> getParts() { return Collections.unmodifiableList(parts); }

    /** "Lecture 2: The Relational Model". Also used as the topic of its parts. */
    public String getDisplayTitle() { return "Lecture " + number + ": " + title; }

    /** Changes number and title, and the topic of every part with them. */
    public final void rename(int newNumber, String newTitle) {
        if (newNumber < 1 || newNumber > 999)
            throw new IllegalArgumentException("The lecture number must be between 1 and 999.");
        String text = Validate.text(newTitle, "Lecture title");
        this.number = newNumber;
        this.title = text;
        for (LearningResource part : parts)
            part.update(part.getTitle(), part.getContent(), getDisplayTitle(),
                    part.getResourceType(), part.getDifficulty());
    }

    /** Package-private: Course keeps its resource list and its lectures consistent. */
    void addPart(LearningResource part) { parts.add(Validate.required(part, "Part")); }

    boolean removePart(LearningResource part) { return parts.remove(part); }

    /** All parts joined, for a summary or a quiz on the whole lecture. */
    public String getFullText() {
        StringBuilder text = new StringBuilder();
        for (LearningResource part : parts)
            text.append(part.getTitle()).append("\n").append(part.getContent()).append("\n\n");
        return text.toString().trim();
    }

    @Override
    public String toString() { return getDisplayTitle(); }
}
