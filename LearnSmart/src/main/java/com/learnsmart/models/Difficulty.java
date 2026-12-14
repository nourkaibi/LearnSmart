package com.learnsmart.models;

/** Difficulty levels shared by learning resources and the AI service. */
public enum Difficulty {
    BEGINNER, INTERMEDIATE, ADVANCED;

    @Override
    public String toString() { return label(); }

    public String label() {
        return name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
    }
}
