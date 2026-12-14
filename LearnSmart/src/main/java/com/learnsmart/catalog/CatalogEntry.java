package com.learnsmart.catalog;

/**
 * One course of a programme for a level and semester.
 *
 * @param scope    who takes it: ALL, MAJOR:x, MINOR:x or MINOR:x@y
 * @param optional true for electives and options, which are not ticked by default
 * @param note     a short explanation for options, or ""
 */
public record CatalogEntry(int level, int semester, String scope, String code, String title,
                           boolean optional, String note) {

    public String label() {
        return code + " - " + title + (note.isEmpty() ? "" : "  (" + note + ")");
    }
}
