package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.catalog.CatalogEntry;
import com.learnsmart.catalog.CatalogService;
import com.learnsmart.catalog.Programme;
import com.learnsmart.catalog.ProgrammeChoice;
import com.learnsmart.catalog.ProgrammeLoader;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Student;
import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogTest {
    private final CatalogService catalog = CatalogService.included();
    private final Programme tbs = catalog.getProgrammes().get(0);

    private List<String> codes(int level, int semester, String major, String minor) {
        return tbs.coursesFor(new ProgrammeChoice("TBS", level, semester, major, minor)).stream()
                .filter(e -> !e.optional()).map(CatalogEntry::code).toList();
    }

    @Test
    void tbsProgrammeIsIncluded() {
        assertEquals("TBS", tbs.getCode());
        assertEquals(4, tbs.getLevels().size());
        assertEquals(5, tbs.getMajors().size());
        assertTrue(tbs.getMinors().containsKey("IBE"));
        assertFalse(tbs.getMajors().containsKey("IBE"), "IBE is a minor only");
    }

    @Test
    void freshmanSemesterNeedsNoMajor() {
        List<String> courses = codes(1, 1, null, null);
        assertEquals(List.of("NBC 100", "NBC 101", "NBC 110", "CS 100", "BCOR 100", "BCOR 110", "BCOR 120"), courses);
    }

    @Test
    void juniorCoursesCombineMajorAndTheRightMinor() {
        // IT major with BA minor, Junior semester 1.
        List<String> courses = codes(3, 1, "IT", "BA");
        assertTrue(courses.containsAll(List.of("IT 300", "IT 320", "IT 325", "IT 350")));
        assertTrue(courses.containsAll(List.of("BA 340", "BA 350")), courses.toString());
        assertEquals(6, courses.size());
        // The Finance minor differs with a BA major (ACCT 310 instead of FIN 440).
        assertTrue(codes(4, 1, "BA", "FIN").contains("ACCT 310"));
        assertTrue(codes(4, 1, "ACCT", "FIN").contains("FIN 440"));
        // Marketing has no special Finance minor, so the general one is used.
        assertTrue(codes(4, 1, "MRK", "FIN").contains("FIN 440"));
    }

    @Test
    void rulesAreChecked() {
        assertThrows(IllegalArgumentException.class,
                () -> tbs.coursesFor(new ProgrammeChoice("TBS", 3, 1, "IT", "IT")), "same major and minor");
        assertThrows(IllegalArgumentException.class,
                () -> tbs.coursesFor(new ProgrammeChoice("TBS", 3, 1, "IBE", "IT")), "IBE is minor only");
        assertThrows(IllegalArgumentException.class,
                () -> tbs.coursesFor(new ProgrammeChoice("TBS", 4, 1, "IT", null)), "minor needed");
        assertThrows(IllegalArgumentException.class,
                () -> tbs.coursesFor(new ProgrammeChoice("TBS", 5, 1, null, null)), "no fifth level");
        assertFalse(tbs.coursesFor(new ProgrammeChoice("TBS", 3, 2, "FIN", "IBE")).isEmpty());
    }

    @Test
    void optionsAreListedButNotTickedByDefault() {
        List<CatalogEntry> senior = tbs.coursesFor(new ProgrammeChoice("TBS", 4, 2, "FIN", "IT"));
        assertTrue(senior.stream().anyMatch(e -> e.code().equals("FIN 498") && !e.optional()));
        assertTrue(senior.stream().anyMatch(e -> e.code().equals("FIN 499") && e.optional()));
        assertTrue(senior.stream().anyMatch(e -> e.code().equals("IT 491") && e.optional()));
        // Required first.
        assertFalse(senior.get(0).optional());
    }

    @Test
    void everyCombinationGivesCoursesWithoutDuplicates() {
        for (int level = 1; level <= 4; level++)
            for (int semester = 1; semester <= 2; semester++)
                for (String major : tbs.getMajors().keySet())
                    for (String minor : tbs.getMinors().keySet()) {
                        if (major.equals(minor)) continue;
                        var entries = tbs.coursesFor(new ProgrammeChoice("TBS", level, semester, major, minor));
                        assertFalse(entries.isEmpty());
                        assertEquals(entries.size(), entries.stream().map(CatalogEntry::code).distinct().count());
                    }
    }

    @Test
    void addingCoursesSkipsOnesAlreadyFollowedAndRemembersTheChoice() {
        Student student = SampleData.createSampleStudent();   // already has BCOR 110
        ProgrammeChoice choice = new ProgrammeChoice("TBS", 1, 1, null, null);
        var added = catalog.addCourses(student, tbs, choice, tbs.coursesFor(choice));
        assertEquals(6, added.size());
        assertEquals(12, student.getCourses().size());
        assertEquals(choice, student.getProgrammeChoice().orElseThrow());
        assertTrue(catalog.addCourses(student, tbs, choice, tbs.coursesFor(choice)).isEmpty());
    }

    @Test
    void badProgrammeFilesNameTheLine() {
        ProgrammeLoader loader = new ProgrammeLoader();
        var error = assertThrows(IllegalArgumentException.class, () -> loader.parse(List.of(
                "SCHOOL|X|School X", "LEVELS|One", "SEMESTERS|Only", "COURSE|1|1|ALL|A 1")));
        assertTrue(error.getMessage().startsWith("Line 4"));
        assertThrows(IllegalArgumentException.class, () -> loader.parse(List.of(
                "SCHOOL|X|School X", "LEVELS|One", "SEMESTERS|Only", "COURSE|2|1|ALL|A 1|Title")));
        Programme simple = loader.parse(List.of("SCHOOL|X|School X", "LEVELS|Year 1;Year 2",
                "SEMESTERS|Autumn;Spring", "COURSE|2|2|ALL|MATH 2|Algebra"));
        assertEquals(List.of("MATH 2"), simple.coursesFor(new ProgrammeChoice("X", 2, 2, null, null))
                .stream().map(CatalogEntry::code).toList());
    }
}
