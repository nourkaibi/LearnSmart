package com.learnsmart.strategies;

import com.learnsmart.models.Student;

/** One way of deciding what a student should do next. */
public interface RecommendationStrategy {
    Recommendation recommend(Student student);
}
