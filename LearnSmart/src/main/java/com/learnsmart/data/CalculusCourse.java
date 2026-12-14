package com.learnsmart.data;

import static com.learnsmart.data.QuestionFactory.choice;
import static com.learnsmart.data.QuestionFactory.number;
import static com.learnsmart.data.QuestionFactory.trueFalse;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;

/** Study notes and quiz for BCOR 110 - Calculus for Business. */
final class CalculusCourse {
    private CalculusCourse() { }

    static Course create() {
        Course course = new Course(2, "BCOR 110", "Calculus for Business",
                "Functions, limits, derivatives, optimisation and integrals applied to business.");

        course.addResource(new LearningResource(201, "Limits and continuity",
                "A limit describes the value a function approaches as x approaches a point. If direct substitution gives 0/0, simplify (for example by factoring) and evaluate again. A function is continuous when the limit equals the function value.",
                "Limits", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(202, "Derivative rules and marginal analysis",
                "The power rule says the derivative of x^n is n x^(n-1). Marginal cost and marginal revenue are the derivatives of total cost and total revenue. They estimate the effect of one more unit.",
                "Derivatives", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(203, "Optimising profit",
                "Find critical points by setting the first derivative to zero. A negative second derivative indicates a local maximum and a positive one a local minimum. Profit is stationary where marginal revenue equals marginal cost.",
                "Optimisation", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(204, "Integrals in business",
                "Integration reverses differentiation, so integrating marginal cost gives total cost up to a constant. The constant is the fixed cost. A definite integral measures accumulated change over an interval.",
                "Integration", "Study note", Difficulty.INTERMEDIATE));

        Quiz quiz = new Quiz(2, "Calculus for Business Quiz");
        quiz.addQuestion(number("Limits",
                "Evaluate the limit of (x^2 - 9) / (x - 3) as x approaches 3.",
                6, "Factor: (x - 3)(x + 3)/(x - 3) = x + 3, which tends to 6."));
        quiz.addQuestion(trueFalse("Limits",
                "If a function has a limit at a point, it must be continuous at that point.",
                false, "The function may be undefined there or have a different value."));
        quiz.addQuestion(number("Derivatives",
                "Total cost is C(q) = 2q^2 + 5q + 100. What is the marginal cost at q = 10?",
                45, "C'(q) = 4q + 5, so C'(10) = 45."));
        quiz.addQuestion(choice("Derivatives",
                "What is the derivative of f(x) = ln(3x) for x > 0?",
                'A', "ln(3x) = ln 3 + ln x, so the derivative is 1/x.",
                "1/x", "3/x", "1/(3x)", "3 ln x"));
        quiz.addQuestion(number("Optimisation",
                "Profit is P(q) = -2q^2 + 80q - 300. Which quantity q maximises profit?",
                20, "P'(q) = -4q + 80 = 0 gives q = 20, and P'' = -4 < 0."));
        quiz.addQuestion(choice("Optimisation",
                "f'(a) = 0 and f''(a) > 0. What is at x = a?",
                'B', "A positive second derivative means the curve is convex there.",
                "A local maximum", "A local minimum", "A vertical asymptote", "Nothing can be concluded"));
        quiz.addQuestion(choice("Integration",
                "Marginal cost is C'(q) = 6q + 4 and fixed cost is 50. Which is C(q)?",
                'C', "Integrate to 3q^2 + 4q + K, with K = C(0) = 50.",
                "6q^2 + 4q + 50", "3q^2 + 4q", "3q^2 + 4q + 50", "6 + 50q"));
        quiz.addQuestion(number("Integration",
                "Compute the definite integral of 2x from x = 1 to x = 4.",
                15, "An antiderivative is x^2, so 16 - 1 = 15."));

        course.addQuiz(quiz);
        course.addQuiz(quickCheck());
        return course;
    }

    /** A shorter second quiz on the same topics. */
    private static Quiz quickCheck() {
        Quiz quiz = new Quiz(12, "Calculus for Business - Quick check");
        quiz.addQuestion(QuestionFactory.number("Derivatives",
                "What is the derivative of 4x^3 at x = 2?",
                48, "The derivative is 12x^2, and 12 x 4 = 48."));
        quiz.addQuestion(QuestionFactory.trueFalse("Limits",
                "A function is continuous at a point when its limit there equals the function value.",
                true, "That is the definition of continuity at a point."));
        quiz.addQuestion(QuestionFactory.choice("Optimisation",
                "At a critical point the second derivative is negative. What does this indicate?",
                'A', "A negative second derivative means the curve bends down: a local maximum.",
                "A local maximum", "A local minimum", "An inflection point", "Nothing at all"));
        quiz.addQuestion(QuestionFactory.choice("Integration",
                "Integrating marginal cost gives total cost up to a constant. What is that constant?",
                'C', "At zero output only fixed cost remains.",
                "Marginal revenue", "Average cost", "Fixed cost", "Profit"));
        quiz.addQuestion(QuestionFactory.number("Limits",
                "What is the limit of (x^2 - 9) / (x - 3) as x approaches 3?",
                6, "Factor: (x - 3)(x + 3) / (x - 3) = x + 3, which tends to 6."));
        return quiz;
    }
}
