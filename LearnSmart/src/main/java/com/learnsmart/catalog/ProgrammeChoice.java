package com.learnsmart.catalog;

import java.io.Serializable;

/**
 * Where a student is in a programme: level and semester (both from 1) and, from
 * the level where they are chosen, a major and a minor (codes, or null).
 */
public record ProgrammeChoice(String school, int level, int semester, String major, String minor)
        implements Serializable { }
