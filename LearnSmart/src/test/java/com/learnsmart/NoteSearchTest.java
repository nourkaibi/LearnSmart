package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.data.SampleData;
import com.learnsmart.models.Student;
import com.learnsmart.services.NoteSearch;
import org.junit.jupiter.api.Test;

class NoteSearchTest {
    private final NoteSearch search = new NoteSearch();

    @Test
    void findsTheMostRelevantNoteFirst() {
        var results = search.search(SampleData.createSampleStudent(),
                "What is the bullwhip effect?");
        assertEquals("Bullwhip effect", results.get(0).getTitle());
        assertTrue(results.size() <= 3);
    }

    @Test
    void returnsNothingForUnrelatedOrEmptyQuestions() {
        var student = SampleData.createSampleStudent();
        assertTrue(search.search(student, "volcanoes").isEmpty());
        assertTrue(search.search(student, "what is the").isEmpty());
        assertTrue(search.search(student, "").isEmpty());
    }

    @Test
    void studentWithoutCoursesGetsNoResults() {
        var empty = new Student(2, "New", "new@example.com");
        assertTrue(search.search(empty, "SQL").isEmpty());
    }
}
