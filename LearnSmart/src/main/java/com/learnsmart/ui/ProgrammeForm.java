package com.learnsmart.ui;

import com.learnsmart.app.AppContext;
import com.learnsmart.catalog.CatalogEntry;
import com.learnsmart.catalog.Programme;
import com.learnsmart.catalog.ProgrammeChoice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Adds courses from a school programme in the console. */
class ProgrammeForm extends Screen {

    ProgrammeForm(Console console, AppContext context) { super(console, context); }

    @Override
    public void show() { run(); }

    void run() {
        Programme programme = console.choose("SCHOOL", context.catalog().getProgrammes());
        if (programme == null) return;
        int level = pick("LEVEL", programme.getLevels());
        if (level == 0) return;
        int semester = pick("SEMESTER", programme.getSemesters());
        if (semester == 0) return;
        String major = null;
        String minor = null;
        if (programme.needsMajorAndMinor(level)) {
            major = pickCode("MAJOR", programme.getMajors());
            if (major == null) return;
            minor = pickCode("MINOR (must differ from the major)", programme.getMinors());
            if (minor == null) return;
        }
        ProgrammeChoice choice = new ProgrammeChoice(programme.getCode(), level, semester, major, minor);
        try {
            List<CatalogEntry> entries = programme.coursesFor(choice);
            List<CatalogEntry> chosen = new ArrayList<>();
            console.title(programme.describe(choice));
            for (CatalogEntry entry : entries) {
                boolean take = entry.optional()
                        ? console.confirm("Optional: " + entry.label() + ". Add it?")
                        : true;
                if (!entry.optional()) console.print("  " + entry.label());
                if (take) chosen.add(entry);
            }
            var added = context.catalog().addCourses(student(), programme, choice, chosen);
            saveChanges();
            console.print("Added " + added.size() + " course(s). Courses you already had were skipped.");
        } catch (IllegalArgumentException ex) {
            console.print("Not done: " + ex.getMessage());
        }
    }

    private int pick(String title, List<String> names) {
        String name = console.choose(title, names);
        return name == null ? 0 : names.indexOf(name) + 1;
    }

    private String pickCode(String title, Map<String, String> names) {
        String name = console.choose(title, new ArrayList<>(names.values()));
        return name == null ? null : names.entrySet().stream().filter(e -> e.getValue().equals(name))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }
}
