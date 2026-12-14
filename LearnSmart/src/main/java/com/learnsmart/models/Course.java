package com.learnsmart.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A university course. It is composed of its learning resources and quizzes. */
public class Course implements Serializable {
    private static final long serialVersionUID = 2L;

    private final int courseId;
    private String code;
    private String name;
    private String description;
    private final List<LearningResource> resources = new ArrayList<>();
    private final List<Quiz> quizzes = new ArrayList<>();
    /** Not final: data saved by an older version has no lectures yet (see lectures()). */
    private List<Lecture> lectures = new ArrayList<>();
    private List<MindMap> mindMaps = new ArrayList<>();
    private java.time.LocalDate examDate;

    public Course(int courseId, String code, String name, String description) {
        this.courseId = Validate.positive(courseId, "Course ID");
        update(code, name, description);
    }

    public int getCourseId() { return courseId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<LearningResource> getResources() { return Collections.unmodifiableList(resources); }
    public List<Quiz> getQuizzes() { return Collections.unmodifiableList(quizzes); }

    /**
     * Changes the course details. Package-private: Student.editCourse checks that
     * the new code is not used by another course first.
     */
    final void update(String code, String name, String description) {
        String newCode = Validate.text(code, "Course code");
        String newName = Validate.text(name, "Course name");
        String newDescription = Validate.text(description, "Description");
        this.code = newCode;
        this.name = newName;
        this.description = newDescription;
    }

    public boolean addResource(LearningResource resource) {
        if (resource == null || resources.stream()
                .anyMatch(r -> r.getResourceId() == resource.getResourceId())) return false;
        resources.add(resource);
        return true;
    }

    /** Removes a note. A lecture part is also removed from its lecture; an empty lecture is removed. */
    public boolean removeResource(LearningResource resource) {
        lectureOf(resource).ifPresent(lecture -> {
            lecture.removePart(resource);
            if (lecture.getParts().isEmpty()) lectures().remove(lecture);
        });
        return resources.remove(resource);
    }

    // ---------- exam date ----------

    public java.util.Optional<java.time.LocalDate> getExamDate() { return java.util.Optional.ofNullable(examDate); }

    /** Sets or clears (null) the exam date. */
    public void setExamDate(java.time.LocalDate date) { this.examDate = date; }

    // ---------- mind maps ----------

    private List<MindMap> mindMaps() {
        if (mindMaps == null) mindMaps = new ArrayList<>();
        return mindMaps;
    }

    public List<MindMap> getMindMaps() { return Collections.unmodifiableList(mindMaps()); }

    public void addMindMap(MindMap map) { mindMaps().add(Validate.required(map, "Mind map")); }

    public boolean removeMindMap(MindMap map) { return mindMaps().remove(map); }

    // ---------- lectures ----------

    private List<Lecture> lectures() {
        if (lectures == null) lectures = new ArrayList<>();
        return lectures;
    }

    /** The lectures, ordered by number. */
    public List<Lecture> getLectures() {
        List<Lecture> sorted = new ArrayList<>(lectures());
        sorted.sort(java.util.Comparator.comparingInt(Lecture::getNumber));
        return Collections.unmodifiableList(sorted);
    }

    /** Adds a lecture and its parts. Two lectures cannot have the same number. */
    public void addLecture(Lecture lecture, List<LearningResource> parts) {
        Validate.required(lecture, "Lecture");
        if (parts == null || parts.isEmpty())
            throw new IllegalArgumentException("A lecture needs at least one part.");
        if (findLecture(lecture.getNumber()).isPresent())
            throw new IllegalArgumentException("Lecture " + lecture.getNumber() + " already exists in " + code + ".");
        for (LearningResource part : parts) {
            if (!addResource(part)) throw new IllegalArgumentException("A part has an ID that is already used.");
            lecture.addPart(part);
        }
        lectures().add(lecture);
    }

    /** Renames or renumbers a lecture; the new number must be free. */
    public void renameLecture(Lecture lecture, int number, String title) {
        if (!lectures().contains(lecture)) throw new IllegalArgumentException("Unknown lecture.");
        findLecture(number).filter(other -> other != lecture).ifPresent(other -> {
            throw new IllegalArgumentException("Lecture " + number + " already exists.");
        });
        lecture.rename(number, title);
    }

    /** Removes a lecture and all its parts. */
    public boolean removeLecture(Lecture lecture) {
        if (!lectures().remove(lecture)) return false;
        lecture.getParts().forEach(resources::remove);
        return true;
    }

    public java.util.Optional<Lecture> findLecture(int number) {
        return lectures().stream().filter(l -> l.getNumber() == number).findFirst();
    }

    public java.util.Optional<Lecture> lectureOf(LearningResource resource) {
        return lectures().stream().filter(l -> l.getParts().contains(resource)).findFirst();
    }

    /** Notes that are not part of a lecture. */
    public List<LearningResource> getLooseNotes() {
        return resources.stream().filter(r -> lectureOf(r).isEmpty()).toList();
    }

    public int nextLectureNumber() {
        return lectures().stream().mapToInt(Lecture::getNumber).max().orElse(0) + 1;
    }

    public boolean addQuiz(Quiz quiz) {
        if (quiz == null || quizzes.stream()
                .anyMatch(q -> q.getQuizId() == quiz.getQuizId())) return false;
        quizzes.add(quiz);
        return true;
    }

    /** Package-private: Student.removeQuiz also deletes the attempts of the quiz. */
    boolean removeQuiz(Quiz quiz) { return quizzes.remove(quiz); }

    public boolean hasQuiz(Quiz quiz) { return quizzes.contains(quiz); }

    public List<LearningResource> findResourcesByTopic(String topic) {
        return resources.stream().filter(r -> r.getTopic().equalsIgnoreCase(topic)).toList();
    }

    /** The distinct topics of the resources and questions, in the order found. */
    public List<String> getTopics() {
        List<String> topics = new ArrayList<>();
        resources.forEach(r -> addTopic(topics, r.getTopic()));
        quizzes.forEach(q -> q.getQuestions().forEach(x -> addTopic(topics, x.getTopic())));
        return topics;
    }

    private static void addTopic(List<String> topics, String topic) {
        String key = topic.toLowerCase(Locale.ROOT);
        if (topics.stream().noneMatch(t -> t.toLowerCase(Locale.ROOT).equals(key)))
            topics.add(topic);
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
