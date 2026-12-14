package com.learnsmart.data;

import static com.learnsmart.data.QuestionFactory.choice;
import static com.learnsmart.data.QuestionFactory.trueFalse;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;

/** Study notes and quiz for IT 320 - Object-Oriented Programming. */
final class OopCourse {
    private OopCourse() { }

    static Course create() {
        Course course = new Course(5, "IT 320", "Object-Oriented Programming",
                "Classes, encapsulation, inheritance, polymorphism and interfaces in Java.");

        course.addResource(new LearningResource(501, "Encapsulation",
                "Encapsulation keeps state private and changes it only through methods that enforce the rules. Returning an unmodifiable view stops callers from editing an internal list. Getters and setters should exist only when needed.",
                "Encapsulation", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(502, "Inheritance and abstract classes",
                "A subclass uses extends to specialise a superclass, and Java allows only one direct superclass. An abstract class cannot be instantiated and may declare abstract methods. Prefer composition when there is no true is-a relationship.",
                "Inheritance", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(503, "Polymorphism",
                "With overriding, the object's runtime class decides which instance method runs. Overloading is resolved at compile time from the parameter types. Static methods are hidden rather than overridden.",
                "Polymorphism", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(504, "Interfaces and design",
                "An interface defines a contract that unrelated classes can implement. A class may implement several interfaces. Depending on interfaces lets you replace an implementation without changing the caller.",
                "Interfaces", "Study note", Difficulty.INTERMEDIATE));

        Quiz quiz = new Quiz(5, "Object-Oriented Programming Quiz");
        quiz.addQuestion(choice("Encapsulation",
                "A getter returns the internal ArrayList directly. What is the main risk?",
                'B', "The caller receives a reference and can modify the object's state.",
                "The list is copied twice", "Callers can change internal state and bypass validation", "The class cannot compile", "The list becomes static"));
        quiz.addQuestion(trueFalse("Encapsulation",
                "A private field can be accessed directly by another object of the same class.",
                true, "In Java, private access is limited to the class, not to one object."));
        quiz.addQuestion(choice("Inheritance",
                "Which statement about abstract classes is correct?",
                'D', "They can have constructors, fields and concrete methods, but no direct instances.",
                "All their methods must be abstract", "They cannot have constructors", "A class can extend two of them", "They cannot be instantiated directly"));
        quiz.addQuestion(trueFalse("Inheritance",
                "A subclass constructor runs its superclass constructor before executing the rest of its own body.",
                true, "super(...) is called explicitly or inserted implicitly as the first step."));
        quiz.addQuestion(choice("Polymorphism",
                "class A { String hi() { return \"A\"; } }  class B extends A { @Override String hi() { return \"B\"; } }  What does  A x = new B(); x.hi()  return?",
                'B', "Dynamic dispatch uses the runtime class, which is B.",
                "\"A\"", "\"B\"", "A compile error", "null"));
        quiz.addQuestion(choice("Polymorphism",
                "Two methods named add differ only in their parameter types. What is this?",
                'A', "Same name with different parameter lists is overloading.",
                "Overloading", "Overriding", "Encapsulation", "Casting"));
        quiz.addQuestion(choice("Interfaces",
                "Why does a Quiz store List<Question> instead of one list per question type?",
                'C', "New subclasses work without changing Quiz.",
                "It uses no memory", "It prevents all runtime errors", "New question types can be added without changing Quiz", "Java forbids more than one list"));
        quiz.addQuestion(trueFalse("Interfaces",
                "A Java class can implement more than one interface.",
                true, "List them after implements, separated by commas."));

        course.addQuiz(quiz);
        course.addQuiz(quickCheck());
        return course;
    }

    /** A shorter second quiz on the same topics. */
    private static Quiz quickCheck() {
        Quiz quiz = new Quiz(15, "Object-Oriented Programming - Quick check");
        quiz.addQuestion(QuestionFactory.trueFalse("Inheritance",
                "A Java class can extend two classes.",
                false, "Java allows only one direct superclass."));
        quiz.addQuestion(QuestionFactory.choice("Polymorphism",
                "When is method overloading resolved?",
                'A', "The compiler picks the overload from the parameter types.",
                "At compile time", "At run time", "When the class is loaded", "Never"));
        quiz.addQuestion(QuestionFactory.choice("Encapsulation",
                "What is the safest way for a getter to expose an internal list?",
                'B', "An unmodifiable view lets callers read the list without changing it.",
                "Return the list itself", "Return an unmodifiable view", "Make the list public", "Make the list static"));
        quiz.addQuestion(QuestionFactory.trueFalse("Interfaces",
                "Depending on an interface lets you replace an implementation without changing the caller.",
                true, "The caller only knows the contract, not the class."));
        quiz.addQuestion(QuestionFactory.choice("Polymorphism",
                "What happens to a static method redeclared in a subclass?",
                'D', "Static methods are hidden, not overridden.",
                "It is overridden", "It causes a compile error", "It becomes abstract", "It is hidden"));
        return quiz;
    }
}
