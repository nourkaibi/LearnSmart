package com.learnsmart.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A school's programme: its levels, semesters, majors, minors and the courses
 * of every semester. It is read from a text file, so another school can be added
 * without changing the code.
 */
public class Programme {
    private final String code;
    private final String name;
    private final List<String> levels;
    private final List<String> semesters;
    private final int chooseFrom;
    private final Map<String, String> majors;
    private final Map<String, String> minors;
    private final List<CatalogEntry> entries;

    Programme(String code, String name, List<String> levels, List<String> semesters, int chooseFrom,
              Map<String, String> majors, Map<String, String> minors, List<CatalogEntry> entries) {
        this.code = code;
        this.name = name;
        this.levels = List.copyOf(levels);
        this.semesters = List.copyOf(semesters);
        this.chooseFrom = chooseFrom;
        this.majors = Collections.unmodifiableMap(new LinkedHashMap<>(majors));
        this.minors = Collections.unmodifiableMap(new LinkedHashMap<>(minors));
        this.entries = List.copyOf(entries);
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public List<String> getLevels() { return levels; }
    public List<String> getSemesters() { return semesters; }
    public Map<String, String> getMajors() { return majors; }
    public Map<String, String> getMinors() { return minors; }

    /** True if a major and a minor must be chosen at this level. */
    public boolean needsMajorAndMinor(int level) { return chooseFrom > 0 && level >= chooseFrom; }

    public int getChooseFromLevel() { return chooseFrom; }

    /** Throws IllegalArgumentException with a readable message if the choice breaks a rule. */
    public void validate(ProgrammeChoice choice) {
        if (choice.level() < 1 || choice.level() > levels.size())
            throw new IllegalArgumentException("Choose a level.");
        if (choice.semester() < 1 || choice.semester() > semesters.size())
            throw new IllegalArgumentException("Choose a semester.");
        if (!needsMajorAndMinor(choice.level())) return;
        String levelName = levels.get(chooseFrom - 1);
        if (choice.major() == null || !majors.containsKey(choice.major()))
            throw new IllegalArgumentException("From " + levelName + " level, choose a major.");
        if (choice.minor() == null || !minors.containsKey(choice.minor()))
            throw new IllegalArgumentException("From " + levelName + " level, choose a minor.");
        if (choice.major().equals(choice.minor()))
            throw new IllegalArgumentException("The minor must be different from the major.");
    }

    /**
     * The courses of one semester for this choice, without duplicates: the common
     * courses, the major's courses and the minor's courses for that major.
     */
    public List<CatalogEntry> coursesFor(ProgrammeChoice choice) {
        validate(choice);
        String major = needsMajorAndMinor(choice.level()) ? choice.major() : null;
        String minor = needsMajorAndMinor(choice.level()) ? choice.minor() : null;
        boolean specificMinor = minor != null && entries.stream()
                .anyMatch(e -> e.scope().equals("MINOR:" + minor + "@" + major));
        List<CatalogEntry> result = new ArrayList<>();
        Set<String> codes = new LinkedHashSet<>();
        for (CatalogEntry e : entries) {
            if (e.level() != choice.level() || e.semester() != choice.semester()) continue;
            boolean applies = e.scope().equals("ALL")
                    || (major != null && e.scope().equals("MAJOR:" + major))
                    || (minor != null && (specificMinor
                            ? e.scope().equals("MINOR:" + minor + "@" + major)
                            : e.scope().equals("MINOR:" + minor)));
            if (applies && codes.add(e.code())) result.add(e);
        }
        // Required courses first, then the options.
        result.sort((a, b) -> Boolean.compare(a.optional(), b.optional()));
        return result;
    }

    /** "Junior, Semester 1 (Fall), major Accounting, minor Finance". */
    public String describe(ProgrammeChoice choice) {
        String text = levels.get(choice.level() - 1) + ", " + semesters.get(choice.semester() - 1);
        if (needsMajorAndMinor(choice.level()))
            text += ", major " + majors.get(choice.major()) + ", minor " + minors.get(choice.minor());
        return text;
    }

    @Override
    public String toString() { return name; }
}
