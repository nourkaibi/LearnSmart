package com.learnsmart.data;

import com.learnsmart.models.Course;
import java.util.List;

/** The six sample courses. Each call returns new objects. */
public final class CourseCatalog {
    private CourseCatalog() { }

    public static List<Course> createCourses() {
        return List.of(
                BusinessSimulationCourse.create(),
                CalculusCourse.create(),
                SupplyChainCourse.create(),
                BusinessIntelligenceCourse.create(),
                OopCourse.create(),
                WebServicesCourse.create());
    }
}
