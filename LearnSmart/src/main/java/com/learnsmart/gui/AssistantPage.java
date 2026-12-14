package com.learnsmart.gui;

import com.learnsmart.ai.AISettingsStore;
import com.learnsmart.ai.PracticeRequest;
import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.strategies.GoalBasedStrategy;
import com.learnsmart.strategies.Recommendation;
import com.learnsmart.strategies.RecommendationStrategy;
import com.learnsmart.strategies.WeaknessBasedStrategy;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Recommendations, AI practice quizzes, questions and summaries. AI requests
 * run in the background so the window never freezes.
 */
class AssistantPage extends Page {
    private static final long serialVersionUID = 1L;

    private final transient AISettingsStore settings;
    private final JLabel providerName = Widgets.label("", Theme.BOLD, Theme.INK);
    private final JCheckBox outage = new JCheckBox("Simulate an outage");
    private final JCheckBox walks = new JCheckBox("Let Pip walk around now and then", true);
    private final JComboBox<Course> course = new JComboBox<>();
    private final JComboBox<String> topic = new JComboBox<>();
    private final JComboBox<Difficulty> level = new JComboBox<>(Difficulty.values());
    private final JSpinner count = new JSpinner(new SpinnerNumberModel(5, 1, PracticeRequest.MAX_QUESTIONS, 1));
    private final JTextField question = new JTextField(20);
    private final JComboBox<LearningResource> note = new JComboBox<>();
    private final JTextArea output = Widgets.textArea();
    private final JLabel busy = Widgets.label(" ", Theme.BOLD, Theme.MUTED);
    private final PillButton practiseRecommendation = new PillButton("Create practice quiz", Theme.PINK, this::practiseRecommendation);
    private final List<JComponent> actions = new ArrayList<>();
    private transient Recommendation lastRecommendation;
    private boolean refreshing;

    AssistantPage(Shell shell, AISettingsStore settings) {
        super(shell, "Study assistant", "Recommendations and AI help, based on your results and notes.",
                Theme.PINK);
        this.settings = settings;
        outage.setOpaque(false);
        outage.addActionListener(e -> {
            context().provider().setOnline(!outage.isSelected());
            updateProvider();
            shell.companion().say(outage.isSelected() ? shell.companion().coach().aiOffline(null)
                    : com.learnsmart.coach.CoachMessage.say(com.learnsmart.coach.Mood.HAPPY, "I'm back online!"));
        });
        topic.setEditable(true);
        course.addActionListener(e -> { if (!refreshing) fillTopics(); });
        question.addActionListener(e -> ask());
        note.setPrototypeDisplayValue(new LearningResource(1, "A fairly long note title", "x", "topic",
                "Study note", Difficulty.BEGINNER));

        walks.setOpaque(false);
        walks.addActionListener(e -> {
            shell.companion().setWalking(walks.isSelected());
            if (walks.isSelected()) shell.stroll("Thanks! Off I go!");
        });
        RoundedPanel aiCard = Widgets.card("AI provider", stack(providerName, outage, walks),
                new PillButton("Settings", Theme.PINK, true, this::openSettings));

        PillButton review = action(new PillButton("What to review?", Theme.PINK,
                () -> recommend(new WeaknessBasedStrategy())));
        PillButton nextGoal = action(new PillButton("Next goal?", Theme.PINK, true,
                () -> recommend(new GoalBasedStrategy())));
        JPanel recommendButtons = Widgets.transparent(new GridLayout(1, 2, 8, 0));
        recommendButtons.add(review);
        recommendButtons.add(nextGoal);
        RoundedPanel recommendCard = Widgets.card("Recommendations", recommendButtons);

        JPanel practiceForm = Widgets.transparent(new GridBagLayout());
        int row = 0;
        row = field(practiceForm, row, "Course", course);
        row = field(practiceForm, row, "Topic", topic);
        row = field(practiceForm, row, "Level", level);
        field(practiceForm, row, "Questions", count);
        RoundedPanel practiceCard = Widgets.card("AI practice quiz", practiceForm,
                action(new PillButton("Generate", Theme.PINK, this::generate)));

        RoundedPanel askCard = Widgets.card("Ask a question", question,
                action(new PillButton("Ask", Theme.SKY, this::ask)));
        RoundedPanel summaryCard = Widgets.card("Summarise a note", note,
                action(new PillButton("Summarise", Theme.MINT, this::summarise)));

        JPanel left = Widgets.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 12, 0);
        for (JComponent card : new JComponent[]{aiCard, recommendCard, practiceCard, askCard, summaryCard})
            left.add(card, c);
        c.weighty = 1;
        left.add(Widgets.transparent(null), c);

        practiseRecommendation.setVisible(false);
        RoundedPanel answerCard = Widgets.card(null, Widgets.scroll(output));
        JPanel head = Widgets.transparent(new BorderLayout(0, 6));
        head.add(new PenguinPanel(shell.companion(), 96, 300, () -> shell.companion().remind(student())),
                BorderLayout.CENTER);
        head.add(busy, BorderLayout.SOUTH);
        answerCard.add(head, BorderLayout.NORTH);
        answerCard.add(Widgets.row(practiseRecommendation), BorderLayout.SOUTH);

        add(Widgets.split(Widgets.column(left), 0.4, answerCard), BorderLayout.CENTER);
        Widgets.setText(output, "Ask for a recommendation, generate a practice quiz or ask a question.\n\n"
                + "Practice quizzes are added to the course, so you can take them on the Quizzes page"
                + " and they count in your progress.");
    }

    private <T extends JComponent> T action(T button) {
        actions.add(button);
        return button;
    }

    private static JPanel stack(JComponent... items) {
        JPanel panel = Widgets.transparent(new GridLayout(0, 1, 0, 4));
        for (JComponent item : items) panel.add(item);
        return panel;
    }

    private static int field(JPanel form, int row, String label, JComponent input) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(3, 0, 3, 8);
        c.anchor = GridBagConstraints.WEST;
        form.add(Widgets.label(label, Theme.BOLD, Theme.INK), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(input, c);
        return row + 1;
    }

    @Override
    public void refresh() {
        refreshing = true;
        Object selectedCourse = course.getSelectedItem();
        course.removeAllItems();
        student().getCourses().forEach(course::addItem);
        if (selectedCourse != null && student().getCourses().contains(selectedCourse))
            course.setSelectedItem(selectedCourse);
        Object selectedNote = note.getSelectedItem();
        note.removeAllItems();
        student().getCourses().forEach(c -> c.getResources().forEach(note::addItem));
        if (selectedNote != null) note.setSelectedItem(selectedNote);
        refreshing = false;
        fillTopics();
        updateProvider();
    }

    private void fillTopics() {
        Object typed = topic.getEditor().getItem();
        topic.removeAllItems();
        Course chosen = (Course) course.getSelectedItem();
        if (chosen != null) chosen.getTopics().forEach(topic::addItem);
        if (typed != null && !typed.toString().isBlank()) topic.setSelectedItem(typed);
    }

    private void updateProvider() {
        providerName.setText(context().provider().getName());
        outage.setSelected(!context().provider().isOnline());
    }

    private void openSettings() {
        if (AISettingsDialog.show(this, context(), settings)) {
            updateProvider();
            shell.changed();
        }
    }

    /** Runs an AI request in the background and shows its text. */
    private void run(String message, Supplier<String> work) {
        busy.setText(message);
        actions.forEach(a -> a.setEnabled(false));
        listenToAI();
        shell.companion().say(shell.companion().coach().thinking());
        Widgets.inBackground(this, work, text -> {
            Widgets.setText(output, text);
            shell.companion().say(context().ai().usedFallback()
                    ? shell.companion().coach().aiOffline(context().ai().getLastProblem())
                    : com.learnsmart.coach.CoachMessage.say(com.learnsmart.coach.Mood.HAPPY, "Here you go! Ask me anything else."));
        }, () -> {
            busy.setText(" ");
            actions.forEach(a -> a.setEnabled(true));
        });
    }

    /** Shows retry messages ("Gemini is busy, trying again in 10 s") while a request runs. */
    private void listenToAI() {
        context().setAIStatusListener(message ->
                javax.swing.SwingUtilities.invokeLater(() -> busy.setText("<html>" + message + "</html>")));
    }

    private void recommend(RecommendationStrategy strategy) {
        context().recommendations().setStrategy(strategy);
        lastRecommendation = context().recommendations().recommend(student());
        Widgets.setText(output, TextReports.recommendation(lastRecommendation));
        shell.companion().say(lastRecommendation.hasPractice()
                ? com.learnsmart.coach.CoachMessage.say(com.learnsmart.coach.Mood.ENCOURAGING,
                        "Let's work on " + lastRecommendation.practiceTopic() + " together. Want a practice quiz?")
                : com.learnsmart.coach.CoachMessage.think(com.learnsmart.coach.Mood.HAPPY, lastRecommendation.headline()));
        practiseRecommendation.setVisible(lastRecommendation.hasPractice());
    }

    private void practiseRecommendation() {
        if (lastRecommendation == null || !lastRecommendation.hasPractice()) return;
        Recommendation chosen = lastRecommendation;
        startPractice(chosen.course(), chosen.practiceTopic(), Difficulty.INTERMEDIATE,
                com.learnsmart.services.RecommendationService.PRACTICE_QUESTIONS);
    }

    private void generate() {
        Course chosen = (Course) course.getSelectedItem();
        String subject = String.valueOf(topic.getEditor().getItem()).trim();
        if (chosen == null || subject.isEmpty()) {
            Widgets.error(this, "Choose a course and type or pick a topic.");
            return;
        }
        startPractice(chosen, subject, (Difficulty) level.getSelectedItem(), (Integer) count.getValue());
    }

    /** Generates in the background, lets the student check the questions, then saves. */
    private void startPractice(Course target, String subject, Difficulty difficulty, int questions) {
        actions.forEach(a -> a.setEnabled(false));
        practiseRecommendation.setEnabled(false);
        PracticeFlow.start(this, shell, target, subject, java.util.List.of(), difficulty, questions,
                text -> busy.setText("<html>" + text + "</html>"), () -> {
                    actions.forEach(a -> a.setEnabled(true));
                    practiseRecommendation.setEnabled(true);
                    updateProvider();
                });
    }

    private void ask() {
        String text = question.getText().trim();
        if (text.isEmpty()) {
            Widgets.error(this, "Type a question first.");
            return;
        }
        hideQuizButtons();
        run("Thinking...", () -> TextReports.answer(context(), text));
    }

    private void summarise() {
        LearningResource selected = (LearningResource) note.getSelectedItem();
        if (selected == null) {
            Widgets.error(this, "Add a note first.");
            return;
        }
        hideQuizButtons();
        run("Summarising...", () -> TextReports.summary(context(), selected));
    }

    private void hideQuizButtons() {
        practiseRecommendation.setVisible(false);
    }
}
