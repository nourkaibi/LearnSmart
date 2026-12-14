package com.learnsmart.ui;

import com.learnsmart.app.AppContext;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Courses and their notes: browse, search, add, edit, delete, import and export. */
public class LibraryScreen extends Screen {

    public LibraryScreen(Console console, AppContext context) { super(console, context); }

    @Override
    public void show() {
        int choice;
        while ((choice = console.menu("COURSES, LECTURES AND NOTES", "Back", "Browse a course",
                "Search notes", "Add a course", "Edit a course", "Delete a course",
                "Add a note", "Edit a note", "Delete a note",
                "Import courses from a file", "Export a course to a file",
                "Add courses from a school programme", "Import a lecture (PDF or text)",
                "Delete a lecture")) != 0) {
            switch (choice) {
                case 11 -> new ProgrammeForm(console, context).run();
                case 12 -> importLecture();
                case 13 -> deleteLecture();
                case 1 -> browse();
                case 2 -> search();
                case 3 -> attempt(this::addCourse);
                case 4 -> attempt(this::editCourse);
                case 5 -> deleteCourse();
                case 6 -> attempt(this::addNote);
                case 7 -> attempt(this::editNote);
                case 8 -> deleteNote();
                case 9 -> importCourses();
                case 10 -> exportCourse();
                default -> { }
            }
        }
    }

    private void browse() {
        Course course = chooseCourse("YOUR COURSES");
        if (course == null) return;
        console.print(course.getDescription());
        console.print("Quizzes: " + course.getQuizzes().size());
        for (var lecture : course.getLectures()) {
            console.print(lecture.getDisplayTitle());
            lecture.getParts().forEach(p -> console.print("    " + p.getTitle() + " (" + p.getResourceType() + ")"));
        }
        LearningResource note = console.choose("READ WHICH PART OR NOTE?", course.getResources());
        if (note != null) console.print("\n" + note.getTitle() + "\n" + note.getContent());
    }

    private void search() {
        String query = console.readText("Search for: ");
        List<LearningResource> matches = student().getCourses().stream()
                .flatMap(c -> c.getResources().stream())
                .filter(r -> r.matches(query)).toList();
        if (matches.isEmpty()) console.print("No matching notes.");
        matches.forEach(console::print);
    }

    private void addCourse() {
        Course course = new Course(student().nextCourseId(),
                console.readText("Course code: "), console.readText("Course name: "),
                console.readText("Description: "));
        if (!student().enrollInCourse(course))
            throw new IllegalArgumentException("A course with this code already exists.");
        saveChanges();
        console.print("Course added.");
    }

    private void editCourse() {
        Course course = chooseCourse("EDIT WHICH COURSE?");
        if (course == null) return;
        student().editCourse(course, console.readOrKeep("Code", course.getCode()),
                console.readOrKeep("Name", course.getName()),
                console.readOrKeep("Description", course.getDescription()));
        saveChanges();
        console.print("Course updated.");
    }

    private void deleteCourse() {
        Course course = chooseCourse("DELETE WHICH COURSE?");
        if (course == null) return;
        if (!console.confirm("Delete " + course + " with its notes, quizzes, goals and results?")) return;
        student().removeCourse(course);
        saveChanges();
        console.print("Course deleted.");
    }

    private void addNote() {
        Course course = chooseCourse("ADD A NOTE TO");
        if (course == null) return;
        String title = console.readText("Title: ");
        String content = console.readText("Content: ");
        String topic = console.readText("Topic (use the same topic as related questions): ");
        String type = console.readText("Type (Study note, Video, Article...): ");
        Difficulty level = console.choose("DIFFICULTY", Arrays.asList(Difficulty.values()));
        if (level == null) return;
        course.addResource(new LearningResource(student().nextResourceId(),
                title, content, topic, type, level));
        saveChanges();
        console.print("Note added.");
    }

    private LearningResource chooseNote(String title) {
        Course course = chooseCourse(title + " - COURSE");
        return course == null ? null : console.choose(title, course.getResources());
    }

    private void editNote() {
        LearningResource note = chooseNote("EDIT WHICH NOTE?");
        if (note == null) return;
        String title = console.readOrKeep("Title", note.getTitle());
        String content = console.readOrKeep("Content", note.getContent());
        String topic = console.readOrKeep("Topic", note.getTopic());
        String type = console.readOrKeep("Type", note.getResourceType());
        Difficulty level = console.choose("DIFFICULTY (0 = keep " + note.getDifficulty() + ")",
                Arrays.asList(Difficulty.values()));
        note.update(title, content, topic, type, level == null ? note.getDifficulty() : level);
        saveChanges();
        console.print("Note updated.");
    }

    private void deleteNote() {
        LearningResource note = chooseNote("DELETE WHICH NOTE?");
        if (note == null || !console.confirm("Delete \"" + note.getTitle() + "\"?")) return;
        student().courseOf(note).ifPresent(c -> c.removeResource(note));
        saveChanges();
        console.print("Note deleted.");
    }

    private void importCourses() {
        // Windows "Copy as path" surrounds the path with quotes.
        String path = console.readText(
                "Path of the course file (e.g. examples/marketing-course.txt): ").replace("\"", "");
        try {
            var courses = context.importer().importFile(student(), Path.of(path));
            saveChanges();
            console.print("Imported " + courses.size() + " course(s):");
            courses.forEach(console::print);
        } catch (IOException | InvalidPathException ex) {
            console.print("The file could not be read. Check the path.");
        } catch (IllegalArgumentException ex) {
            console.print("Nothing was imported. " + ex.getMessage());
        }
    }

    private void exportCourse() {
        Course course = chooseCourse("EXPORT WHICH COURSE?");
        if (course == null) return;
        String path = console.readText("Save as (e.g. my-course.txt): ").replace("\"", "");
        try {
            context.exporter().export(course, Path.of(path));
            console.print("Saved to " + Path.of(path).toAbsolutePath());
        } catch (IOException | InvalidPathException ex) {
            console.print("The file could not be written.");
        }
    }

    private void importLecture() {
        Course course = chooseCourse("IMPORT A LECTURE INTO");
        if (course == null) return;
        String path = console.readText("Path of the PDF or text file: ").replace("\"", "");
        try {
            var preview = context.lectureImporter().preview(course, Path.of(path));
            console.print("Found " + preview.parts().size() + " parts:");
            int i = 1;
            for (var part : preview.parts())
                console.print("  Part " + i++ + " - " + part.title() + " (" + part.pages() + ")");
            int number = Integer.parseInt(console.readOrKeep("Lecture number",
                    String.valueOf(preview.number())));
            String title = console.readOrKeep("Lecture title", preview.title());
            var lecture = context.lectureImporter().importLecture(student(), course, preview, number, title);
            saveChanges();
            console.print("Imported " + lecture.getDisplayTitle() + ".");
        } catch (IOException | InvalidPathException ex) {
            console.print("The file could not be read. Check the path.");
        } catch (NumberFormatException ex) {
            console.print("Not done: the lecture number must be a whole number.");
        } catch (IllegalArgumentException ex) {
            console.print("Not done: " + ex.getMessage());
        }
    }

    private void deleteLecture() {
        Course course = chooseCourse("COURSE");
        if (course == null) return;
        var lecture = console.choose("DELETE WHICH LECTURE?", course.getLectures());
        if (lecture != null && console.confirm("Delete " + lecture + " and its parts?")) {
            course.removeLecture(lecture);
            saveChanges();
        }
    }
}
