package com.learnsmart.catalog;

import com.learnsmart.models.Course;
import com.learnsmart.models.Student;
import java.util.ArrayList;
import java.util.List;

/** Adds the courses chosen from a programme to a student, without duplicates. */
public class CatalogService {
    private final List<Programme> programmes;

    public CatalogService(List<Programme> programmes) { this.programmes = List.copyOf(programmes); }

    /** The programmes included in the application. */
    public static CatalogService included() { return new CatalogService(new ProgrammeLoader().loadIncluded()); }

    public List<Programme> getProgrammes() { return programmes; }

    /**
     * Enrols the student in the given entries. Courses whose code the student
     * already follows are skipped. Remembers the choice in the profile.
     *
     * @return the new courses
     */
    public List<Course> addCourses(Student student, Programme programme, ProgrammeChoice choice,
                                   List<CatalogEntry> entries) {
        programme.validate(choice);
        List<Course> added = new ArrayList<>();
        String where = programme.getCode() + " - " + programme.describe(choice);
        for (CatalogEntry entry : entries) {
            Course course = new Course(student.nextCourseId(), entry.code(), entry.title(), where);
            if (student.enrollInCourse(course)) added.add(course);
        }
        student.setProgrammeChoice(choice);
        return added;
    }
}
