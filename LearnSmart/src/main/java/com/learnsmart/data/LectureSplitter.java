package com.learnsmart.data;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cuts the pages of a lecture into parts of a useful size, keeps the page
 * numbers, and finds a title for each part from its first page.
 */
public final class LectureSplitter {
    /** A part is closed once it has about this many characters. */
    public static final int PART_SIZE = 3500;
    private static final Pattern NUMBER_IN_NAME = Pattern.compile(
            "(?i)(?:lecture|lec|chapter|chap|ch|cours|chapitre|week|session|unit|topic)[\\s_.-]*0*(\\d{1,3})");
    private static final Pattern LECTURE_PREFIX = Pattern.compile(
            "(?i)^(?:lecture|chapter|chapitre|cours|session|unit|week)\\s*\\d{0,3}\\s*[:.\\-–]?\\s*");

    /** One part: its title, first and last page (from 1) and its text. */
    public record Part(String title, int firstPage, int lastPage, String text) {
        public String pages() {
            return firstPage == lastPage ? "page " + firstPage : "pages " + firstPage + "-" + lastPage;
        }
    }

    private LectureSplitter() { }

    public static List<Part> split(List<String> pages) {
        List<Part> parts = new ArrayList<>();
        int total = pages.stream().mapToInt(p -> clean(p).length()).sum();
        boolean single = total <= PART_SIZE * 1.4;
        StringBuilder text = new StringBuilder();
        int first = 1;
        for (int i = 0; i < pages.size(); i++) {
            String page = clean(pages.get(i));
            if (page.isEmpty() && text.length() == 0) {
                first = i + 2;
                continue;
            }
            text.append(page).append("\n\n");
            boolean last = i == pages.size() - 1;
            if (last || (!single && text.length() >= PART_SIZE)) {
                String content = text.toString().trim();
                if (!content.isEmpty())
                    parts.add(new Part(titleOf(clean(pages.get(first - 1)), parts.size() + 1),
                            first, i + 1, content));
                text.setLength(0);
                first = i + 2;
            }
        }
        return parts;
    }

    /** Collapses spaces, removes empty lines and lone page numbers. */
    static String clean(String page) {
        StringBuilder out = new StringBuilder();
        for (String line : page.split("\\R")) {
            String l = line.replaceAll("[\\s\\u00A0]+", " ").trim();
            if (l.isEmpty() || l.matches("\\d{1,3}") || l.matches("(?i)page \\d+( of \\d+)?")) continue;
            out.append(l).append('\n');
        }
        return out.toString().trim();
    }

    /** The first line that looks like a title, or "Part n". */
    static String titleOf(String page, int partNumber) {
        for (String line : page.split("\\R")) {
            String candidate = LECTURE_PREFIX.matcher(line).replaceFirst("").trim();
            if (candidate.length() >= 3 && candidate.length() <= 90 && candidate.matches(".*\\p{L}{2,}.*"))
                return candidate;
        }
        return "Part " + partNumber;
    }

    /** The lecture number in a file name such as "Lecture 03.pdf" or "chap5.pdf", or 0. */
    public static int numberIn(String fileName) {
        Matcher m = NUMBER_IN_NAME.matcher(fileName);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** A title for the whole lecture: the first title-like line of the first page. */
    public static String lectureTitle(List<String> pages, String fileName) {
        for (String page : pages) {
            String c = clean(page);
            if (c.isEmpty()) continue;
            String title = titleOf(c, 0);
            return title.equals("Part 0") ? baseName(fileName) : title;
        }
        return baseName(fileName);
    }

    static String baseName(String fileName) {
        String name = fileName.replaceAll("\\.[A-Za-z0-9]{1,4}$", "").replace('_', ' ').trim();
        return name.isEmpty() ? "Imported lecture" : name;
    }
}
