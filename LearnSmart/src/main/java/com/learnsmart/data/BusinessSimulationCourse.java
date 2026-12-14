package com.learnsmart.data;

import static com.learnsmart.data.QuestionFactory.choice;
import static com.learnsmart.data.QuestionFactory.number;
import static com.learnsmart.data.QuestionFactory.trueFalse;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;

/** Study notes and quiz for BUS-SIM - Business Simulation. */
final class BusinessSimulationCourse {
    private BusinessSimulationCourse() { }

    static Course create() {
        Course course = new Course(1, "BUS-SIM", "Business Simulation",
                "Run a virtual company: pricing, production, marketing and financial decisions.");

        course.addResource(new LearningResource(101, "Break-even analysis",
                "The break-even quantity is fixed cost divided by the unit contribution margin (price minus unit variable cost). Above that quantity every extra unit adds its contribution margin to profit. It assumes constant price and unit cost.",
                "Break-even analysis", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(102, "Pricing and demand",
                "Price elasticity of demand is the percentage change in quantity divided by the percentage change in price. If demand is elastic (absolute value above 1), raising the price lowers revenue. Check how competitors react before changing a price.",
                "Pricing and demand", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(103, "Reading cash flow",
                "Profit and cash are different: sales on credit raise profit before any money arrives. A cash budget lists expected receipts and payments per period. A profitable firm can fail if it runs out of cash.",
                "Cash flow", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(104, "Planning simulation rounds",
                "Choose one clear strategy, such as cost leadership or differentiation, and keep decisions consistent with it. After each round compare forecasts with actual results. Change few variables at a time so you can see their effect.",
                "Strategy", "Study note", Difficulty.ADVANCED));

        Quiz quiz = new Quiz(1, "Business Simulation Quiz");
        quiz.addQuestion(number("Break-even analysis",
                "Fixed costs are 12000 TND, the selling price is 50 TND and the variable cost is 30 TND per unit. How many units are needed to break even?",
                600, "Break-even = 12000 / (50 - 30) = 600 units."));
        quiz.addQuestion(choice("Break-even analysis",
                "Fixed costs rise while price and unit variable cost stay the same. What happens to the break-even quantity?",
                'A', "More units are needed to cover the larger fixed cost.",
                "It increases", "It decreases", "It stays the same", "It becomes zero"));
        quiz.addQuestion(number("Pricing and demand",
                "A 10% price increase causes quantity demanded to fall by 15%. What is the price elasticity of demand? (include the sign)",
                -1.5, "Elasticity = -15% / +10% = -1.5."));
        quiz.addQuestion(choice("Pricing and demand",
                "Demand for your product is price elastic. What does a price cut do to total revenue, other things equal?",
                'C', "Quantity rises proportionally more than price falls, so revenue increases.",
                "Revenue falls", "Revenue stays constant", "Revenue rises", "Profit is guaranteed to rise"));
        quiz.addQuestion(trueFalse("Cash flow",
                "A company that reports a profit always has enough cash to pay its bills.",
                false, "Credit sales, inventory and investments can tie up cash."));
        quiz.addQuestion(choice("Cash flow",
                "Which event lowers cash immediately but is not entirely an expense of the current period?",
                'D', "The machine is an asset whose cost is spread over time through depreciation.",
                "Recording depreciation", "Selling goods on credit", "Receiving a customer payment", "Buying a machine paid in cash"));
        quiz.addQuestion(choice("Strategy",
                "Which set of decisions is most consistent with a differentiation strategy?",
                'B', "Differentiation creates extra value that supports a higher price.",
                "Lowest price and minimal product quality", "Higher quality, brand investment and a premium price", "Cutting all marketing to reduce cost", "Copying each competitor decision every round"));
        quiz.addQuestion(trueFalse("Strategy",
                "Changing many decisions at once makes it harder to know which one caused a change in results.",
                true, "Effects are confounded when several variables move together."));

        course.addQuiz(quiz);
        course.addQuiz(quickCheck());
        return course;
    }

    /** A shorter second quiz on the same topics. */
    private static Quiz quickCheck() {
        Quiz quiz = new Quiz(11, "Business Simulation - Quick check");
        quiz.addQuestion(QuestionFactory.number("Break-even analysis",
                "Fixed costs are 7500, the price is 40 and the unit variable cost is 25. What is the break-even quantity?",
                500, "7500 / (40 - 25) = 500 units."));
        quiz.addQuestion(QuestionFactory.trueFalse("Pricing and demand",
                "If demand is elastic, a price increase lowers revenue.",
                true, "With elasticity above 1 in absolute value, quantity falls proportionally more than price rises."));
        quiz.addQuestion(QuestionFactory.choice("Cash flow",
                "Why can a profitable firm still fail?",
                'A', "Profit is not cash: a firm that cannot pay its bills fails even if it is profitable.",
                "It runs out of cash", "Its prices are too high", "It has too many customers", "Its profit is taxed"));
        quiz.addQuestion(QuestionFactory.trueFalse("Strategy",
                "Changing many decisions in one round makes it easier to see the effect of each one.",
                false, "Change few variables at a time so that their effect can be identified."));
        quiz.addQuestion(QuestionFactory.choice("Pricing and demand",
                "After a 10% price rise, quantity falls by 20%. What is the absolute price elasticity?",
                'B', "20% / 10% = 2, so demand is elastic.",
                "0.5", "2", "10", "30"));
        return quiz;
    }
}
