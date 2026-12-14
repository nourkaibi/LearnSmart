package com.learnsmart.questions;

/** The kinds of question. The code is used in course files and AI answers. */
public enum QuestionType {
    MULTIPLE_CHOICE("MCQ", "Multiple choice", 2),
    TRUE_FALSE("TF", "True / false", 1),
    NUMERIC("NUM", "Numeric", 3);

    private final String code;
    private final String label;
    private final int defaultPoints;

    QuestionType(String code, String label, int defaultPoints) {
        this.code = code;
        this.label = label;
        this.defaultPoints = defaultPoints;
    }

    public String code() { return code; }
    public int defaultPoints() { return defaultPoints; }

    @Override
    public String toString() { return label; }

    /** Finds a type from its code (MCQ, TF, NUM), ignoring case. */
    public static QuestionType fromCode(String code) {
        for (QuestionType type : values())
            if (type.code.equalsIgnoreCase(code == null ? "" : code.trim())) return type;
        throw new IllegalArgumentException("Unknown question type \"" + code + "\".");
    }
}
