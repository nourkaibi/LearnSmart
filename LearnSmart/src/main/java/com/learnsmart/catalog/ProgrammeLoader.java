package com.learnsmart.catalog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reads programme files (see programmes/tbs.txt for the format). */
public class ProgrammeLoader {

    /** All programmes listed in programmes/index.txt inside the application. */
    public List<Programme> loadIncluded() {
        List<Programme> programmes = new ArrayList<>();
        for (String file : readResource("index.txt")) {
            String name = file.trim();
            if (name.isEmpty() || name.startsWith("#")) continue;
            programmes.add(parse(readResource(name)));
        }
        return programmes;
    }

    private List<String> readResource(String name) {
        try (InputStream in = ProgrammeLoader.class.getResourceAsStream("/programmes/" + name)) {
            if (in == null) throw new IllegalStateException("Missing programme file: " + name);
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines().toList();
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read programme file " + name, ex);
        }
    }

    /** Parses the lines of one programme file. Throws IllegalArgumentException naming the bad line. */
    public Programme parse(List<String> lines) {
        String code = null;
        String name = null;
        List<String> levels = List.of();
        List<String> semesters = List.of();
        int chooseFrom = 0;
        Map<String, String> majors = new LinkedHashMap<>();
        Map<String, String> minors = new LinkedHashMap<>();
        List<CatalogEntry> entries = new ArrayList<>();
        for (int n = 1; n <= lines.size(); n++) {
            String line = lines.get(n - 1).replace("﻿", "").trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] f = Arrays.stream(line.split("\\|", -1)).map(String::trim).toArray(String[]::new);
            try {
                switch (f[0].toUpperCase(Locale.ROOT)) {
                    case "SCHOOL" -> { expect(f, 3); code = f[1]; name = f[2]; }
                    case "LEVELS" -> { expect(f, 2); levels = List.of(f[1].split("\\s*;\\s*")); }
                    case "SEMESTERS" -> { expect(f, 2); semesters = List.of(f[1].split("\\s*;\\s*")); }
                    case "CHOOSE_FROM" -> { expect(f, 2); chooseFrom = Integer.parseInt(f[1]); }
                    case "MAJOR" -> { expect(f, 3); majors.put(f[1], f[2]); }
                    case "MINOR" -> { expect(f, 3); minors.put(f[1], f[2]); }
                    case "COURSE" -> { expect(f, 6); entries.add(entry(f, false, "")); }
                    case "OPTION" -> { expect(f, 7); entries.add(entry(f, true, f[6])); }
                    default -> throw new IllegalArgumentException("Unknown line type \"" + f[0] + "\".");
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Line " + n + ": a number was expected.");
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Line " + n + ": " + ex.getMessage());
            }
        }
        if (code == null || levels.isEmpty() || semesters.isEmpty())
            throw new IllegalArgumentException("A programme needs SCHOOL, LEVELS and SEMESTERS lines.");
        for (CatalogEntry e : entries)
            if (e.level() < 1 || e.level() > levels.size() || e.semester() < 1 || e.semester() > semesters.size())
                throw new IllegalArgumentException(e.code() + " has a level or semester that does not exist.");
        return new Programme(code, name, levels, semesters, chooseFrom, majors, minors, entries);
    }

    private static CatalogEntry entry(String[] f, boolean optional, String note) {
        return new CatalogEntry(Integer.parseInt(f[1]), Integer.parseInt(f[2]), f[3], f[4], f[5], optional, note);
    }

    private static void expect(String[] f, int count) {
        if (f.length != count)
            throw new IllegalArgumentException(f[0] + " needs " + count + " fields separated by |.");
    }
}
