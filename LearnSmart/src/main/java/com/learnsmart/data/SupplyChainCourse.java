package com.learnsmart.data;

import static com.learnsmart.data.QuestionFactory.choice;
import static com.learnsmart.data.QuestionFactory.number;
import static com.learnsmart.data.QuestionFactory.trueFalse;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;

/** Study notes and quiz for BA 420 - Supply Chain Management. */
final class SupplyChainCourse {
    private SupplyChainCourse() { }

    static Course create() {
        Course course = new Course(3, "BA 420", "Supply Chain Management",
                "Inventory, forecasting, logistics and coordination from supplier to customer.");

        course.addResource(new LearningResource(301, "Economic order quantity",
                "EOQ = square root of (2 D S / H), where D is annual demand, S the cost per order and H the annual holding cost per unit. It balances ordering and holding costs. It assumes steady, known demand.",
                "Inventory", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(302, "Reorder point and safety stock",
                "Without safety stock the reorder point equals daily demand times lead time in days. Safety stock is added to protect against uncertain demand or late deliveries. A higher service level needs more safety stock.",
                "Reorder point", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(303, "Demand forecasting",
                "A moving average forecasts the next period from the mean of recent observations. A longer window gives a smoother but slower forecast. Measure accuracy with errors such as the mean absolute deviation.",
                "Forecasting", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(304, "Bullwhip effect",
                "The bullwhip effect is the growth of order variability as we move upstream from retailer to supplier. Causes include order batching, price promotions and forecasting from orders instead of real demand. Sharing point-of-sale data helps reduce it.",
                "Coordination", "Study note", Difficulty.INTERMEDIATE));

        Quiz quiz = new Quiz(3, "Supply Chain Management Quiz");
        quiz.addQuestion(number("Inventory",
                "Annual demand is 1000 units, ordering cost is 40 TND per order and holding cost is 5 TND per unit per year. What is the economic order quantity in units (2 decimals)?",
                126.49, "EOQ = sqrt(2 x 1000 x 40 / 5) = sqrt(16000) = 126.49."));
        quiz.addQuestion(choice("Inventory",
                "In the basic EOQ model, what is true at the optimal order quantity?",
                'B', "Total cost is minimised where the two annual costs are equal.",
                "Holding cost is zero", "Annual ordering cost equals annual holding cost", "Only one order is placed per year", "Safety stock equals demand"));
        quiz.addQuestion(number("Reorder point",
                "Daily demand is 40 units, lead time is 5 days and safety stock is 60 units. What is the reorder point?",
                260, "40 x 5 + 60 = 260 units."));
        quiz.addQuestion(trueFalse("Reorder point",
                "Raising the target service level generally requires more safety stock.",
                true, "Covering more demand scenarios needs a larger buffer."));
        quiz.addQuestion(number("Forecasting",
                "Sales for the last three months were 120, 150 and 180. What is the 3-month moving average forecast for next month?",
                150, "(120 + 150 + 180) / 3 = 150."));
        quiz.addQuestion(trueFalse("Forecasting",
                "A 3-month moving average reacts more slowly to a demand change than a 12-month moving average.",
                false, "The shorter window gives each recent value more weight, so it reacts faster."));
        quiz.addQuestion(choice("Coordination",
                "Which action is most likely to reduce the bullwhip effect?",
                'D', "Everyone then plans from real demand instead of distorted orders.",
                "Ordering in larger, less frequent batches", "Frequent surprise price promotions", "Each stage forecasting only from incoming orders", "Sharing point-of-sale data with suppliers"));
        quiz.addQuestion(choice("Coordination",
                "In a pull system, what triggers production or replenishment?",
                'A', "Pull systems respond to actual consumption.",
                "Actual customer demand", "A long-range forecast only", "Maximum machine capacity", "The supplier's wish to clear stock"));

        course.addQuiz(quiz);
        course.addQuiz(quickCheck());
        return course;
    }

    /** A shorter second quiz on the same topics. */
    private static Quiz quickCheck() {
        Quiz quiz = new Quiz(13, "Supply Chain Management - Quick check");
        quiz.addQuestion(QuestionFactory.number("Reorder point",
                "Daily demand is 40 units and the lead time is 5 days. Without safety stock, what is the reorder point?",
                200, "40 x 5 = 200 units."));
        quiz.addQuestion(QuestionFactory.number("Forecasting",
                "Sales in the last three periods were 10, 14 and 18. What is the 3-period moving-average forecast?",
                14, "(10 + 14 + 18) / 3 = 14."));
        quiz.addQuestion(QuestionFactory.trueFalse("Inventory",
                "The EOQ model assumes steady, known demand.",
                true, "This is one of the main assumptions of the EOQ model."));
        quiz.addQuestion(QuestionFactory.choice("Coordination",
                "Which action helps reduce the bullwhip effect?",
                'D', "Sharing real demand data stops each stage from forecasting from distorted orders.",
                "More price promotions", "Larger order batches", "Forecasting only from orders", "Sharing point-of-sale data"));
        quiz.addQuestion(QuestionFactory.trueFalse("Reorder point",
                "A higher service level needs less safety stock.",
                false, "Protecting against more stock-outs requires more safety stock."));
        return quiz;
    }
}
