package com.learnsmart.ui;

import com.learnsmart.app.AppContext;
import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.questions.Question;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Takes quizzes (optionally shuffled) and creates or edits them. */
public class QuizScreen extends Screen {
    private final QuestionForm form;
    private final Random random = new Random();

    public QuizScreen(Console console, AppContext context) {
        super(console, context);
        form = new QuestionForm(console);
    }

    @Override
    public void show() {
        int choice;
        while ((choice = console.menu("QUIZZES", "Back", "Take a quiz", "Create a quiz",
                "Edit a quiz and its questions", "Delete a quiz")) != 0) {
            switch (choice) {
                case 1 -> take();
                case 2 -> attempt(this::create);
                case 3 -> edit();
                case 4 -> delete();
                default -> { }
            }
        }
    }

    private Quiz chooseQuiz(Course course, String title) {
        return course == null ? null : console.choose(title, course.getQuizzes());
    }

    private void take() {
        Quiz quiz = chooseQuiz(chooseCourse("CHOOSE A COURSE"), "CHOOSE A QUIZ");
        if (quiz == null) return;
        if (quiz.getQuestions().isEmpty()) {
            console.print("This quiz has no questions yet.");
            return;
        }
        List<Question> order = console.confirm("Shuffle the questions?")
                ? quiz.shuffledQuestions(random) : quiz.getQuestions();
        List<String> answers = ask(quiz, order);
        if (answers == null) {
            console.print("Quiz cancelled. Nothing was recorded.");
            return;
        }
        QuizAttempt attempt = quiz.evaluate(order, answers);
        student().recordAttempt(attempt);
        saveChanges();
        console.title("RESULT");
        console.print(TextReports.quizResult(attempt));
    }

    private List<String> ask(Quiz quiz, List<Question> order) {
        console.title(quiz.getTitle());
        console.print(order.size() + " questions, " + quiz.getTotalPoints()
                + " points. Type 'quit' to cancel.");
        List<String> answers = new ArrayList<>();
        for (Question question : order) {
            console.print("\nQuestion " + (answers.size() + 1) + " [" + question.getPoints()
                    + " pt] " + question.getPrompt());
            while (true) {
                String answer = console.readText("Answer (" + question.getAnswerHint() + "): ");
                if (answer.equalsIgnoreCase("quit")) return null;
                if (question.isValidAnswer(answer)) {
                    answers.add(answer);
                    break;
                }
                console.print("That format is not accepted.");
            }
        }
        return answers;
    }

    private void create() {
        Course course = chooseCourse("CREATE A QUIZ IN");
        if (course == null) return;
        Quiz quiz = new Quiz(student().nextQuizId(), console.readText("Quiz title: "));
        course.addQuiz(quiz);
        saveChanges();
        console.print("Quiz created. Now add its questions.");
        editQuestions(course, quiz);
    }

    private void edit() {
        Course course = chooseCourse("COURSE");
        Quiz quiz = chooseQuiz(course, "EDIT WHICH QUIZ?");
        if (quiz != null) editQuestions(course, quiz);
    }

    private void editQuestions(Course course, Quiz quiz) {
        int choice;
        while ((choice = console.menu("EDIT \"" + quiz.getTitle() + "\" ("
                        + quiz.getQuestions().size() + " questions)", "Done",
                "List the questions", "Add a question", "Edit a question", "Delete a question",
                "Rename the quiz")) != 0) {
            switch (choice) {
                case 1 -> list(quiz);
                case 2 -> attempt(() -> {
                    Question question = form.create(course);
                    if (question == null) return;
                    quiz.addQuestion(question);
                    saveChanges();
                    console.print("Question added.");
                });
                case 3 -> attempt(() -> {
                    Question old = console.choose("EDIT WHICH QUESTION?", quiz.getQuestions());
                    if (old == null) return;
                    quiz.replaceQuestion(old, form.edit(old));
                    saveChanges();
                    console.print("Question updated.");
                });
                case 4 -> {
                    Question old = console.choose("DELETE WHICH QUESTION?", quiz.getQuestions());
                    if (old != null && console.confirm("Delete this question?")) {
                        quiz.removeQuestion(old);
                        saveChanges();
                    }
                }
                case 5 -> attempt(() -> {
                    quiz.rename(console.readOrKeep("Title", quiz.getTitle()));
                    saveChanges();
                });
                default -> { }
            }
        }
        if (quiz.getQuestions().isEmpty())
            console.print("Note: this quiz has no questions yet, so it cannot be taken.");
    }

    private void list(Quiz quiz) {
        int number = 1;
        for (Question q : quiz.getQuestions())
            console.print(number++ + ". [" + q.getType() + ", " + q.getPoints() + " pt, "
                    + q.getTopic() + "] " + q.getText() + "  -> " + q.getCorrectAnswer());
        if (quiz.getQuestions().isEmpty()) console.print("No questions yet.");
    }

    private void delete() {
        Course course = chooseCourse("COURSE");
        Quiz quiz = chooseQuiz(course, "DELETE WHICH QUIZ?");
        if (quiz == null || !console.confirm("Delete \"" + quiz.getTitle() + "\" and its results?")) return;
        student().removeQuiz(course, quiz);
        saveChanges();
        console.print("Quiz deleted.");
    }
}
