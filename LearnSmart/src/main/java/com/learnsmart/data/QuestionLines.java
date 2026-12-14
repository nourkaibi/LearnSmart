package com.learnsmart.data;

import com.learnsmart.questions.QuestionDraft;
import com.learnsmart.questions.QuestionType;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Reads and writes one question per line. Course files and AI answers use the
 * same format, so both are checked by the same code:
 * <pre>
 * MCQ|topic|question|option 1;option 2;option 3|correct letter|explanation
 * TF|topic|question|true or false|explanation
 * NUM|topic|question|number|explanation
 * </pre>
 */
public final class QuestionLines {
    private QuestionLines() { }

    /** True if the line starts with a question code (MCQ, TF or NUM). */
    public static boolean isQuestionLine(String line) {
        String code = line == null ? "" : line.split("\\|", 2)[0].trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(QuestionType.values()).anyMatch(t -> t.code().equals(code));
    }

    /** Parses one line. Throws IllegalArgumentException with a readable message. */
    public static QuestionDraft parse(String line) {
        String[] f = fields(line);
        QuestionType type = QuestionType.fromCode(f[0]);
        return switch (type) {
            case MULTIPLE_CHOICE -> {
                expect(f, 6);
                List<String> options = Arrays.stream(f[3].split(";", -1)).map(String::trim).toList();
                yield QuestionDraft.of(type, f[1], f[2], options, f[4], f[5]);
            }
            case TRUE_FALSE, NUMERIC -> {
                expect(f, 5);
                yield QuestionDraft.of(type, f[1], f[2], List.of(), f[3], f[4]);
            }
        };
    }

    /** Writes a draft as one line. "|" and ";" in texts are replaced so the line stays readable. */
    public static String format(QuestionDraft d) {
        StringBuilder line = new StringBuilder(d.type().code()).append('|')
                .append(clean(d.topic())).append('|').append(clean(d.text())).append('|');
        if (d.type() == QuestionType.MULTIPLE_CHOICE)
            line.append(String.join(";", d.options().stream()
                    .map(o -> clean(o).replace(';', ',')).toList())).append('|');
        return line.append(clean(d.answer())).append('|').append(clean(d.explanation())).toString();
    }

    /** Splits on "|" and trims every field. */
    static String[] fields(String line) {
        String[] f = line.split("\\|", -1);
        for (int i = 0; i < f.length; i++) f[i] = f[i].trim();
        return f;
    }

    static void expect(String[] fields, int count) {
        if (fields.length != count)
            throw new IllegalArgumentException(fields[0] + " needs " + count
                    + " fields separated by |, but has " + fields.length + ".");
    }

    public static String clean(String text) {
        return text == null ? "" : text.replace('|', '/').replace('\n', ' ').trim();
    }
}
