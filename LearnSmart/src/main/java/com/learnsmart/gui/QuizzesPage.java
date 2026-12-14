package com.learnsmart.gui;

import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;
import com.learnsmart.models.QuizAttempt;
import com.learnsmart.questions.Choice;
import com.learnsmart.questions.Question;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/**
 * Lists the quizzes of a course, edits their questions and runs a quiz one
 * question at a time. Works with every question type through the Question methods.
 */
class QuizzesPage extends Page {
    private static final long serialVersionUID = 1L;
    private static final String MANAGE = "manage";
    private static final String TAKE = "take";

    private final CardLayout views = new CardLayout();
    private final JPanel body = Widgets.transparent(views);
    private final JComboBox<Course> courseBox = new JComboBox<>();
    private final DefaultListModel<Quiz> quizzes = new DefaultListModel<>();
    private final JList<Quiz> quizList = new JList<>(quizzes);
    private final DefaultListModel<Question> questions = new DefaultListModel<>();
    private final JList<Question> questionList = new JList<>(questions);
    private final JCheckBox shuffle = new JCheckBox("Shuffle the questions", true);
    private final PillButton flashcards = new PillButton("Flashcards", Theme.PEACH, true, this::reviewCards);
    private final transient Random random = new Random();

    // taking a quiz
    private final JLabel quizTitle = Widgets.label("", Theme.HEADING, Theme.INK);
    private final JLabel counter = Widgets.label("", Theme.BOLD, Theme.MUTED);
    private final JLabel aiNotice = Widgets.label(" ", Theme.SMALL, Theme.darker(Theme.PINK, 0.55));
    private final ProgressBar progress = new ProgressBar(Theme.SKY, 0);
    private final JPanel questionArea = Widgets.transparent(new BorderLayout(0, 12));
    private final PillButton next = new PillButton("Next", Theme.SKY, this::next);
    private transient Quiz running;
    private transient List<Question> order = List.of();
    private final transient List<String> answers = new ArrayList<>();
    private transient ButtonGroup choices;
    private JTextField typed;
    private boolean refreshing;
    private JPanel resultView;

    QuizzesPage(Shell shell) {
        super(shell, "Quizzes", "Take a quiz, or build your own with any type of question.", Theme.SKY);
        body.add(manageView(), MANAGE);
        body.add(takeView(), TAKE);
        add(body, BorderLayout.CENTER);
    }

    // ---------- the list of quizzes and questions ----------

    private JPanel manageView() {
        courseBox.addActionListener(e -> { if (!refreshing) showQuizzes(null); });
        quizList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        quizList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showQuestions(); });
        quizList.setCellRenderer(new CardRenderer<Quiz>(Theme.SKY) {
            @Override
            protected String title(Quiz q) { return q.getTitle(); }

            @Override
            protected String detail(Quiz q) {
                return (q.isGenerated() ? "AI · " : "") + q.getQuestions().size() + " questions · "
                        + q.getTotalPoints() + " points";
            }

            @Override
            protected String tag(Quiz q) {
                return student().getProgress().latestAttempt(q)
                        .map(a -> String.format(Locale.ROOT, "last %.0f%%", a.getPercentage()))
                        .orElse("not taken");
            }

            @Override
            protected Color tagColor(Quiz q) {
                return student().getProgress().latestAttempt(q)
                        .map(a -> a.getPercentage() >= 70 ? Theme.MINT : Theme.PEACH)
                        .orElse(Theme.tint(Theme.PINK, 0.5));
            }
        });
        questionList.setCellRenderer(new CardRenderer<Question>(Theme.tint(Theme.SKY, 0.3)) {
            @Override
            protected String title(Question q) {
                String text = q.getText();
                return text.length() > 80 ? text.substring(0, 77) + "..." : text;
            }

            @Override
            protected String detail(Question q) {
                return q.getTopic() + " · answer: " + q.getCorrectAnswer() + " · " + q.getPoints() + " pt";
            }

            @Override
            protected String tag(Question q) { return q.getType().toString(); }

            @Override
            protected Color tagColor(Question q) {
                return switch (q.getType()) {
                    case MULTIPLE_CHOICE -> Theme.PINK;
                    case TRUE_FALSE -> Theme.MINT;
                    case NUMERIC -> Theme.PEACH;
                };
            }
        });
        shuffle.setOpaque(false);

        JPanel top = Widgets.transparent(new BorderLayout(0, 8));
        top.add(Widgets.label("Course", Theme.BOLD, Theme.INK), BorderLayout.NORTH);
        top.add(courseBox, BorderLayout.CENTER);
        JPanel listArea = Widgets.transparent(new BorderLayout(0, 10));
        listArea.add(top, BorderLayout.NORTH);
        listArea.add(Widgets.scroll(quizList), BorderLayout.CENTER);
        RoundedPanel quizCard = Widgets.card("Quizzes", listArea);
        JPanel south = Widgets.transparent(new BorderLayout(0, 8));
        JPanel manage = Widgets.transparent(new GridLayout(1, 3, 6, 0));
        manage.add(new PillButton("New quiz", Theme.MINT, this::newQuiz));
        manage.add(new PillButton("Rename", Theme.SKY, true, this::renameQuiz));
        manage.add(new PillButton("Delete", Theme.DANGER, true, this::deleteQuiz));
        south.add(manage, BorderLayout.NORTH);
        JPanel options = Widgets.transparent(new BorderLayout());
        options.add(shuffle, BorderLayout.WEST);
        options.add(flashcards, BorderLayout.EAST);
        south.add(options, BorderLayout.CENTER);
        PillButton start = new PillButton("Start quiz", Theme.SKY, this::start);
        start.setFont(Theme.HEADING);
        south.add(start, BorderLayout.SOUTH);
        quizCard.add(south, BorderLayout.SOUTH);

        RoundedPanel questionCard = Widgets.card("Questions", Widgets.scroll(questionList),
                new PillButton("Add question", Theme.MINT, this::addQuestion),
                new PillButton("Edit", Theme.MINT, true, this::editQuestion),
                new PillButton("Delete", Theme.DANGER, true, this::deleteQuestion));

        return Widgets.split(quizCard, 0.36, questionCard);
    }

    @Override
    public void refresh() {
        if (running != null) return; // do not disturb a running quiz
        refreshing = true;
        Object selected = courseBox.getSelectedItem();
        courseBox.removeAllItems();
        student().getCourses().forEach(courseBox::addItem);
        if (selected != null && student().getCourses().contains(selected)) courseBox.setSelectedItem(selected);
        refreshing = false;
        showQuizzes(quizList.getSelectedValue());
        int due = student().getFlashcards().due(java.time.LocalDate.now()).size();
        flashcards.setText("Flashcards (" + due + " due)");
    }

    private void reviewCards() {
        int reviewed = FlashcardsDialog.review(this, student());
        if (reviewed > 0) {
            shell.changed();
            shell.companion().say(com.learnsmart.coach.CoachMessage.say(com.learnsmart.coach.Mood.HAPPY,
                    reviewed + " flashcards reviewed. Your memory thanks you!"));
        }
        refresh();
    }

    /** Selects a course and a quiz, for example from the assistant page. */
    void select(Course course, Quiz quiz) {
        refresh();
        refreshing = true;
        courseBox.setSelectedItem(course);
        refreshing = false;
        showQuizzes(quiz);
    }

    private Course course() { return (Course) courseBox.getSelectedItem(); }

    private void showQuizzes(Quiz keep) {
        quizzes.clear();
        Course course = course();
        if (course != null) course.getQuizzes().forEach(quizzes::addElement);
        if (keep != null && quizzes.contains(keep)) quizList.setSelectedValue(keep, true);
        else if (!quizzes.isEmpty()) quizList.setSelectedIndex(0);
        showQuestions();
    }

    private void showQuestions() {
        Question keep = questionList.getSelectedValue();
        questions.clear();
        Quiz quiz = quizList.getSelectedValue();
        if (quiz != null) quiz.getQuestions().forEach(questions::addElement);
        if (keep != null && questions.contains(keep)) questionList.setSelectedValue(keep, true);
    }

    private Quiz selectedQuiz() {
        Quiz quiz = quizList.getSelectedValue();
        if (quiz == null) Widgets.error(this, "Select a quiz first, or create one.");
        return quiz;
    }

    private void newQuiz() {
        Course course = course();
        if (course == null) {
            Widgets.error(this, "Add a course first.");
            return;
        }
        JTextField title = new JTextField(26);
        if (!Widgets.form(this, "New quiz in " + course.getCode(), "Title", title)) return;
        Quiz quiz = new Quiz(student().nextQuizId(), title.getText().isBlank() ? "Untitled quiz" : title.getText());
        change(() -> course.addQuiz(quiz));
        quizList.setSelectedValue(quiz, true);
        addQuestion();
    }

    private void renameQuiz() {
        Quiz quiz = selectedQuiz();
        if (quiz == null) return;
        JTextField title = new JTextField(quiz.getTitle(), 26);
        if (Widgets.form(this, "Rename quiz", "Title", title)) change(() -> quiz.rename(title.getText()));
    }

    private void deleteQuiz() {
        Quiz quiz = selectedQuiz();
        if (quiz != null && Widgets.confirm(this, "Delete \"" + quiz.getTitle() + "\" and its results?"))
            change(() -> student().removeQuiz(course(), quiz));
    }

    private void addQuestion() {
        Quiz quiz = selectedQuiz();
        if (quiz == null) return;
        Question created = QuestionEditor.show(this, course(), null);
        if (created != null) change(() -> quiz.addQuestion(created));
    }

    private void editQuestion() {
        Quiz quiz = selectedQuiz();
        Question old = questionList.getSelectedValue();
        if (quiz == null) return;
        if (old == null) {
            Widgets.error(this, "Select a question first.");
            return;
        }
        Question edited = QuestionEditor.show(this, course(), old);
        if (edited != null && change(() -> quiz.replaceQuestion(old, edited)))
            questionList.setSelectedValue(edited, true);
    }

    private void deleteQuestion() {
        Quiz quiz = selectedQuiz();
        Question old = questionList.getSelectedValue();
        if (quiz == null || old == null) return;
        if (Widgets.confirm(this, "Delete this question?")) change(() -> quiz.removeQuestion(old));
    }

    // ---------- taking a quiz ----------

    private JPanel takeView() {
        JPanel head = Widgets.transparent(new BorderLayout(0, 8));
        JPanel titles = Widgets.transparent(new BorderLayout());
        titles.add(quizTitle, BorderLayout.WEST);
        titles.add(counter, BorderLayout.EAST);
        head.add(titles, BorderLayout.NORTH);
        head.add(progress, BorderLayout.CENTER);
        head.add(aiNotice, BorderLayout.SOUTH);
        RoundedPanel card = Widgets.card(null, questionArea);
        card.add(head, BorderLayout.NORTH);
        card.setBorder(Theme.padding(24));
        JPanel buttons = Widgets.transparent(new BorderLayout());
        buttons.add(Widgets.row(new PillButton("Cancel quiz", Theme.DANGER, true, this::cancel)), BorderLayout.WEST);
        buttons.add(Widgets.row(next), BorderLayout.EAST);
        card.add(buttons, BorderLayout.SOUTH);
        return wrap(card);
    }

    /** Starts the selected quiz. */
    void start() {
        Quiz quiz = selectedQuiz();
        if (quiz == null) return;
        if (quiz.getQuestions().isEmpty()) {
            Widgets.error(this, "This quiz has no questions yet. Add some first.");
            return;
        }
        running = quiz;
        order = shuffle.isSelected() ? quiz.shuffledQuestions(random) : quiz.getQuestions();
        answers.clear();
        quizTitle.setText(quiz.getTitle());
        aiNotice.setText(quiz.isGenerated() ? "Made by AI: " + com.learnsmart.app.TextReports.AI_NOTICE : " ");
        views.show(body, TAKE);
        showQuestion();
    }

    private void showQuestion() {
        Question question = order.get(answers.size());
        counter.setText("Question " + (answers.size() + 1) + " of " + order.size()
                + "  ·  " + question.getPoints() + " pt");
        progress.setValue(100.0 * answers.size() / order.size());
        JTextArea text = Widgets.textArea();
        text.setFont(Theme.font(java.awt.Font.PLAIN, 18));
        text.setBorder(BorderFactory.createEmptyBorder(16, 0, 8, 0));
        text.setOpaque(false);
        text.setText(question.getText());

        JPanel input = Widgets.transparent(null);
        input.setLayout(new BoxLayout(input, BoxLayout.Y_AXIS));
        choices = null;
        typed = null;
        if (question.getChoices().isEmpty()) {
            input.add(Widgets.label("Your answer (" + question.getAnswerHint() + ")", Theme.BOLD, Theme.INK));
            input.add(Box.createVerticalStrut(8));
            typed = new JTextField(16);
            typed.setFont(Theme.font(java.awt.Font.PLAIN, 18));
            typed.setMaximumSize(new Dimension(Theme.px(260), Theme.px(40)));
            typed.setAlignmentX(LEFT_ALIGNMENT);
            typed.addActionListener(e -> next());
            input.add(typed);
        } else {
            choices = new ButtonGroup();
            for (Choice choice : question.getChoices()) {
                input.add(optionCard(choice));
                input.add(Box.createVerticalStrut(8));
            }
        }
        questionArea.removeAll();
        questionArea.add(text, BorderLayout.NORTH);
        questionArea.add(input, BorderLayout.CENTER);
        questionArea.revalidate();
        questionArea.repaint();
        // The wrapped question text knows its height only after a first layout.
        javax.swing.SwingUtilities.invokeLater(questionArea::revalidate);
        next.setText(answers.size() + 1 == order.size() ? "Finish" : "Next");
        if (typed != null) typed.requestFocusInWindow();
    }

    /** One answer option as a rounded card containing a radio button. */
    private JPanel optionCard(Choice choice) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), Theme.tint(Theme.SKY, 0.6), null, 16);
        card.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JRadioButton button = new JRadioButton(choice.label());
        button.setActionCommand(choice.value());
        button.setOpaque(false);
        button.setFont(Theme.font(java.awt.Font.PLAIN, 16));
        button.addItemListener(e -> card.setFill(button.isSelected() ? Theme.SKY : Theme.tint(Theme.SKY, 0.6)));
        choices.add(button);
        card.add(button);
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(48)));
        return card;
    }

    private void next() {
        if (running == null) return;
        Question question = order.get(answers.size());
        String answer = typed != null ? typed.getText().trim()
                : choices.getSelection() == null ? null : choices.getSelection().getActionCommand();
        if (!question.isValidAnswer(answer)) {
            Widgets.error(this, typed != null ? "Enter " + question.getAnswerHint() + "." : "Select an answer.");
            return;
        }
        answers.add(answer);
        if (answers.size() < order.size()) showQuestion();
        else finish();
    }

    private void finish() {
        QuizAttempt attempt = running.evaluate(order, answers);
        student().recordAttempt(attempt);
        shell.changed();
        shell.companion().say(shell.companion().coach().afterQuiz(attempt));
        if (attempt.getPercentage() >= 85) {
            Chime.play(Chime.Tune.CELEBRATE);
            shell.stroll("Yay! " + Math.round(attempt.getPercentage()) + "%!");
        }
        Quiz finished = running;
        running = null;
        showResult(attempt, finished);
    }

    private void showResult(QuizAttempt attempt, Quiz quiz) {
        boolean passed = attempt.getPercentage() >= 70;
        RoundedPanel score = new RoundedPanel(new GridLayout(0, 1), passed ? Theme.MINT : Theme.PEACH, null, 24);
        score.setBorder(Theme.padding(20));
        score.add(Widgets.label(String.format(Locale.ROOT, "%.0f%%", attempt.getPercentage()),
                Theme.font(java.awt.Font.BOLD, 44), Theme.INK));
        score.add(Widgets.label(attempt.getScore() + " / " + attempt.getTotalPoints() + " points",
                Theme.HEADING, Theme.INK));
        score.add(Widgets.label(passed ? "Well done!" : "Keep practising", Theme.BODY, Theme.INK));
        JTextArea review = Widgets.textArea();
        Widgets.setText(review, TextReports.quizResult(attempt)
                + (quiz.isGenerated() ? "\n\n" + TextReports.AI_NOTICE : ""));
        RoundedPanel card = Widgets.card("Result: " + quiz.getTitle(), Widgets.scroll(review),
                new PillButton("Retake", Theme.SKY, true, () -> {
                    views.show(body, MANAGE);
                    quizList.setSelectedValue(quiz, true);
                    start();
                }),
                new PillButton("Back to quizzes", Theme.SKY, () -> {
                    views.show(body, MANAGE);
                    refresh();
                }));
        card.add(score, BorderLayout.WEST);
        if (resultView != null) body.remove(resultView);
        resultView = wrap(card);
        body.add(resultView, "result");
        views.show(body, "result");
    }

    private void cancel() {
        if (!Widgets.confirm(this, "Stop this quiz? Nothing will be recorded.")) return;
        running = null;
        views.show(body, MANAGE);
        refresh();
    }

    private static JPanel wrap(RoundedPanel card) {
        JPanel holder = Widgets.transparent(new BorderLayout());
        holder.add(card, BorderLayout.CENTER);
        return holder;
    }
}
