package com.learnsmart.models;

/** Small validation helpers so every model rejects bad data in the same way. */
final class Validate {
    private Validate() { }

    static String text(String value, String label) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(label + " cannot be empty.");
        return value.trim();
    }

    static int positive(int value, String label) {
        if (value <= 0) throw new IllegalArgumentException(label + " must be positive.");
        return value;
    }

    static <T> T required(T value, String label) {
        if (value == null) throw new IllegalArgumentException(label + " is required.");
        return value;
    }
}
