package com.learnsmart.ai.http;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A very small JSON reader and string quoter, enough for the AI providers'
 * requests and answers, so the project needs no extra library.
 * Objects become Map, arrays List, numbers Double.
 */
public final class Json {
    private final String text;
    private int pos;

    private Json(String text) { this.text = text; }

    /** Parses a JSON document. Throws IllegalArgumentException if it is not valid JSON. */
    public static Object parse(String text) {
        if (text == null) throw new IllegalArgumentException("No JSON text.");
        Json reader = new Json(text);
        reader.skipSpaces();
        Object value = reader.value();
        reader.skipSpaces();
        if (reader.pos != text.length()) throw reader.error("Unexpected text after the JSON value");
        return value;
    }

    /** A JSON string literal, with quotes and escapes. */
    public static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }

    /** Follows a path such as ("candidates", 0, "content") and returns null if any step is missing. */
    public static Object path(Object root, Object... steps) {
        Object current = root;
        for (Object step : steps) {
            if (step instanceof String key && current instanceof Map<?, ?> map) current = map.get(key);
            else if (step instanceof Integer index && current instanceof List<?> list
                    && index >= 0 && index < list.size()) current = list.get(index);
            else return null;
        }
        return current;
    }

    private Object value() {
        if (pos >= text.length()) throw error("Unexpected end of JSON");
        char c = text.charAt(pos);
        return switch (c) {
            case '{' -> object();
            case '[' -> array();
            case '"' -> string();
            case 't' -> literal("true", Boolean.TRUE);
            case 'f' -> literal("false", Boolean.FALSE);
            case 'n' -> literal("null", null);
            default -> number();
        };
    }

    private Map<String, Object> object() {
        Map<String, Object> map = new LinkedHashMap<>();
        pos++;
        skipSpaces();
        if (peek('}')) { pos++; return map; }
        while (true) {
            skipSpaces();
            if (!peek('"')) throw error("Expected a key");
            String key = string();
            skipSpaces();
            expect(':');
            skipSpaces();
            map.put(key, value());
            skipSpaces();
            if (peek(',')) { pos++; continue; }
            expect('}');
            return map;
        }
    }

    private List<Object> array() {
        List<Object> list = new ArrayList<>();
        pos++;
        skipSpaces();
        if (peek(']')) { pos++; return list; }
        while (true) {
            skipSpaces();
            list.add(value());
            skipSpaces();
            if (peek(',')) { pos++; continue; }
            expect(']');
            return list;
        }
    }

    private String string() {
        StringBuilder out = new StringBuilder();
        pos++;
        while (pos < text.length()) {
            char c = text.charAt(pos++);
            if (c == '"') return out.toString();
            if (c != '\\') { out.append(c); continue; }
            if (pos >= text.length()) break;
            char e = text.charAt(pos++);
            switch (e) {
                case 'n' -> out.append('\n');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'u' -> {
                    if (pos + 4 > text.length()) throw error("Bad unicode escape");
                    out.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                    pos += 4;
                }
                default -> out.append(e);
            }
        }
        throw error("Unterminated string");
    }

    private Double number() {
        int start = pos;
        while (pos < text.length() && "+-0123456789.eE".indexOf(text.charAt(pos)) >= 0) pos++;
        if (start == pos) throw error("Unexpected character '" + text.charAt(pos) + "'");
        try {
            return Double.parseDouble(text.substring(start, pos));
        } catch (NumberFormatException ex) {
            throw error("Bad number");
        }
    }

    private Object literal(String word, Object value) {
        if (!text.startsWith(word, pos)) throw error("Unexpected word");
        pos += word.length();
        return value;
    }

    private void skipSpaces() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++;
    }

    private boolean peek(char c) { return pos < text.length() && text.charAt(pos) == c; }

    private void expect(char c) {
        if (!peek(c)) throw error("Expected '" + c + "'");
        pos++;
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " at position " + pos + ".");
    }
}
