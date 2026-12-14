package com.learnsmart.data;

import static com.learnsmart.data.QuestionFactory.choice;
import static com.learnsmart.data.QuestionFactory.number;
import static com.learnsmart.data.QuestionFactory.trueFalse;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;

/** Study notes and quiz for IT 300 - Business Intelligence and Database Management. */
final class BusinessIntelligenceCourse {
    private BusinessIntelligenceCourse() { }

    static Course create() {
        Course course = new Course(4, "IT 300", "Business Intelligence and Database Management",
                "Relational databases, SQL, data warehouses and decision dashboards.");

        course.addResource(new LearningResource(401, "Keys and relationships",
                "A primary key uniquely identifies each row and cannot be null. A foreign key refers to a key in another table and protects referential integrity. A many-to-many relationship needs a junction table.",
                "Databases", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(402, "SQL joins and aggregation",
                "An INNER JOIN returns only matching rows, while a LEFT JOIN keeps every row of the left table. GROUP BY forms groups for functions such as SUM and COUNT. WHERE filters rows before grouping and HAVING filters groups.",
                "SQL", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(403, "Warehouses and star schemas",
                "A star schema has a central fact table of measures linked to descriptive dimension tables. ETL extracts, transforms and loads data from source systems into the warehouse. OLAP supports analysis such as roll-up and drill-down.",
                "Data warehousing", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(404, "KPIs and dashboards",
                "A KPI is a measure tied to a business objective, ideally with a target and a time period. A good dashboard shows few relevant indicators and compares them with targets. Choose the chart that fits the question, such as a line chart for a trend.",
                "Dashboards", "Study note", Difficulty.BEGINNER));

        Quiz quiz = new Quiz(4, "Business Intelligence and Database Management Quiz");
        quiz.addQuestion(choice("Databases",
                "Which statement about a primary key is correct?",
                'C', "A primary key is unique and not null.",
                "It may repeat if rows differ elsewhere", "It may be null", "It uniquely identifies each row", "It must be a single numeric column"));
        quiz.addQuestion(trueFalse("Databases",
                "A many-to-many relationship in a relational database is normally implemented with a junction table.",
                true, "The junction table holds foreign keys to both sides."));
        quiz.addQuestion(choice("SQL",
                "You want all customers, including those with no orders. Which join from Customers to Orders do you use?",
                'B', "LEFT JOIN keeps unmatched rows of the left table.",
                "INNER JOIN", "LEFT JOIN", "CROSS JOIN", "RIGHT JOIN"));
        quiz.addQuestion(choice("SQL",
                "Which clause filters groups after aggregation?",
                'D', "HAVING applies to the grouped result.",
                "WHERE", "ORDER BY", "DISTINCT", "HAVING"));
        quiz.addQuestion(number("SQL",
                "A column holds the values 10, 20, NULL and 30. What does AVG(column) return?",
                20, "AVG ignores NULL: (10 + 20 + 30) / 3 = 20."));
        quiz.addQuestion(choice("Data warehousing",
                "In a star schema for sales, which is normally stored in the fact table?",
                'A', "Facts are numeric measures; the others are descriptive attributes.",
                "Sales amount", "Product category name", "Customer city", "Month name"));
        quiz.addQuestion(trueFalse("Data warehousing",
                "Drill-down moves from summarised data to more detailed data.",
                true, "For example from yearly sales to monthly sales."));
        quiz.addQuestion(choice("Dashboards",
                "Which is the best-defined KPI?",
                'C', "It states the measure, the target and the period.",
                "Be better at sales", "Collect more data", "Raise the monthly repeat-purchase rate to 30% by June", "Make the dashboard colourful"));

        course.addQuiz(quiz);
        course.addQuiz(quickCheck());
        return course;
    }

    /** A shorter second quiz on the same topics. */
    private static Quiz quickCheck() {
        Quiz quiz = new Quiz(14, "Business Intelligence and Database Management - Quick check");
        quiz.addQuestion(QuestionFactory.choice("SQL",
                "Which clause filters groups after GROUP BY?",
                'B', "WHERE filters rows before grouping; HAVING filters the groups.",
                "WHERE", "HAVING", "ORDER BY", "SELECT"));
        quiz.addQuestion(QuestionFactory.trueFalse("Databases",
                "A primary key may contain null values.",
                false, "A primary key must be unique and cannot be null."));
        quiz.addQuestion(QuestionFactory.choice("Data warehousing",
                "In a star schema, where are the numeric measures stored?",
                'A', "The central fact table holds the measures; dimensions describe them.",
                "In the fact table", "In every dimension table", "In the ETL tool", "In the dashboard"));
        quiz.addQuestion(QuestionFactory.trueFalse("Dashboards",
                "A KPI should be tied to a business objective.",
                true, "A KPI measures progress toward an objective, ideally with a target."));
        quiz.addQuestion(QuestionFactory.choice("Databases",
                "What does a many-to-many relationship need in a relational database?",
                'C', "A junction table holds one row per pair of related keys.",
                "A second primary key", "A view", "A junction table", "A trigger"));
        return quiz;
    }
}
