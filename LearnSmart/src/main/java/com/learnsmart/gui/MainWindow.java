package com.learnsmart.gui;

import com.learnsmart.ai.AISettingsStore;
import com.learnsmart.app.AppContext;
import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.Quiz;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** The application window: a sidebar on the left and one page at a time on the right. */
class MainWindow extends JFrame implements Shell {
    private static final long serialVersionUID = 1L;

    private final transient AppContext context;
    private final transient AISettingsStore settings;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, PillButton> navigation = new LinkedHashMap<>();
    private final JLabel saveStatus = Widgets.label("", Theme.SMALL, Theme.MUTED);
    private final JLabel aiStatus = Widgets.label("", Theme.SMALL, Theme.INK);
    private final QuizzesPage quizzes;
    private final transient Companion companion = new Companion();
    private final JLabel timerLabel = Widgets.label(" ", Theme.BOLD, Theme.INK);
    private final javax.swing.Timer reminders;
    private final WalkingPip walker = new WalkingPip();
    private final java.util.Random random = new java.util.Random();
    private final javax.swing.Timer strolls;

    MainWindow(AppContext context, AISettingsStore settings) {
        super("LearnSmart - " + context.student().getName());
        this.context = context;
        this.settings = settings;
        quizzes = new QuizzesPage(this);
        addPage("Courses", Theme.MINT, new CoursesPage(this));
        addPage("Quizzes", Theme.SKY, quizzes);
        addPage("Study with me", Theme.SKY, new StudyPage(this, companion));
        addPage("Mind maps", Theme.MINT, new MindMapsPage(this));
        addPage("Progress", Theme.PEACH, new ProgressPage(this));
        addPage("Assistant", Theme.PINK, new AssistantPage(this, settings));

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar(), BorderLayout.WEST);
        content.setBackground(Theme.BACKGROUND);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
        setGlassPane(walker);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                context.save();
            }
        });
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // Fit the screen: 85% of the usable area, never bigger than the screen.
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(560, screen.width), Math.min(460, screen.height)));
        setSize(Math.max(Math.min(900, screen.width), (int) (screen.width * 0.85)),
                Math.max(Math.min(600, screen.height), (int) (screen.height * 0.88)));
        setLocationRelativeTo(null);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) { adaptToWidth(); }
        });
        show("Courses");
        adaptToWidth();
        updateStatus();
        // Pip greets the student, then gives a reminder now and then.
        companion.say(companion.coach().greeting(context.student(), java.time.LocalDateTime.now()));
        javax.swing.Timer first = new javax.swing.Timer(9000, e -> companion.remind(context.student()));
        first.setRepeats(false);
        first.start();
        reminders = new javax.swing.Timer(180_000, e -> companion.remind(context.student()));
        reminders.start();
        // Now and then (every 4 to 8 minutes) Pip takes a little walk, unless the student is focusing.
        strolls = new javax.swing.Timer(240_000, e -> {
            ((javax.swing.Timer) e.getSource()).setDelay(240_000 + random.nextInt(240_000));
            if (!companion.isQuiet()) stroll(null);
        });
        strolls.start();
    }

    private void addPage(String name, Color color, Page page) {
        pages.put(name, page);
        content.add(page, name);
        PillButton button = new PillButton(name, color, true, () -> show(name));
        button.setHorizontalAlignment(JLabel.LEFT);
        navigation.put(name, button);
    }

    private JPanel side;
    private RoundedPanel who;
    private RoundedPanel aiCard;
    private PenguinPanel sidePip;
    private JLabel logo;
    private boolean compact;

    /** On a narrow window (for example half a screen) the sidebar gets slimmer. */
    void adaptToWidth() {
        boolean narrow = getWidth() < Theme.px(1000);
        if (narrow == compact || side == null) return;
        compact = narrow;
        side.setPreferredSize(new Dimension(Theme.px(narrow ? 160 : 230), 0));
        who.setVisible(!narrow);
        aiCard.setVisible(!narrow);
        sidePip.setBubbleVisible(!narrow);
        logo.setFont(Theme.font(java.awt.Font.BOLD, narrow ? 19 : 26));
        navigation.values().forEach(b -> b.setFont(narrow ? Theme.font(java.awt.Font.BOLD, 12) : Theme.BOLD));
        timerLabel.setFont(narrow ? Theme.SMALL : Theme.BOLD);
        side.revalidate();
        repaint();
    }

    private JComponent sidebar() {
        side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Theme.CARD);
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE), Theme.padding(18)));
        side.setPreferredSize(new Dimension(Theme.px(230), 0));

        logo = Widgets.label("LearnSmart", Theme.font(java.awt.Font.BOLD, 26), Theme.INK);
        JPanel stripe = Widgets.transparent(new GridLayout(1, 4, 4, 0));
        for (Color c : new Color[]{Theme.MINT, Theme.SKY, Theme.PINK, Theme.PEACH})
            stripe.add(new RoundedPanel(null, c, null, 6));
        stripe.setMaximumSize(new Dimension(Theme.px(194), 6));
        stripe.setPreferredSize(new Dimension(Theme.px(194), 6));

        who = new RoundedPanel(new GridLayout(0, 1), Theme.tint(Theme.SKY, 0.4), null, 16);
        who.add(Widgets.label(context.student().getName(), Theme.BOLD, Theme.INK));
        who.add(Widgets.label(context.student().getEmail(), Theme.SMALL, Theme.MUTED));

        add(side, logo);
        side.add(Box.createVerticalStrut(8));
        add(side, stripe);
        side.add(Box.createVerticalStrut(18));
        add(side, who);
        side.add(Box.createVerticalStrut(18));
        for (PillButton button : navigation.values()) {
            add(side, button);
            side.add(Box.createVerticalStrut(8));
        }
        side.add(Box.createVerticalStrut(6));
        timerLabel.setVisible(false);
        add(side, timerLabel);
        side.add(Box.createVerticalGlue());
        sidePip = new PenguinPanel(companion, 58, 78, () -> companion.remind(context.student()));
        add(side, sidePip);
        side.add(Box.createVerticalStrut(10));
        aiCard = new RoundedPanel(new GridLayout(0, 1, 0, 2), Theme.tint(Theme.PINK, 0.65), null, 16);
        aiCard.add(Widgets.label("AI provider", Theme.SMALL, Theme.MUTED));
        aiCard.add(aiStatus);
        add(side, aiCard);
        side.add(Box.createVerticalStrut(10));
        add(side, saveStatus);
        side.add(Box.createVerticalStrut(10));
        PillButton switcher = new PillButton("Switch profile", Theme.LINE, true, this::switchProfile);
        switcher.setToolTipText("Switch profile");
        add(side, switcher);
        return side;
    }

    private static void add(JPanel side, JComponent item) {
        item.setAlignmentX(LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, item.getPreferredSize().height));
        side.add(item);
    }

    private void show(String name) {
        cards.show(content, name);
        navigation.forEach((key, button) -> button.setChosen(key.equals(name)));
        // Every page is Refreshable, so no type checks are needed.
        ((Refreshable) pages.get(name)).refresh();
        updateStatus();
    }

    void updateStatus() {
        aiStatus.setText("<html>" + TextReports.aiStatus(context) + "</html>");
        String problem = context.saveProblem();
        saveStatus.setText(problem == null ? "All changes saved" : "Not saved!");
        saveStatus.setForeground(problem == null ? Theme.MUTED : new Color(0xB00020));
        saveStatus.setToolTipText(problem == null ? context.storageLocation() : problem);
    }

    private void switchProfile() {
        context.save();
        reminders.stop();
        strolls.stop();
        dispose();
        GuiApp.openWindow(context, settings);
    }

    // ---------- Shell ----------

    @Override
    public AppContext context() { return context; }

    @Override
    public void changed() {
        context.save();
        updateStatus();
    }

    @Override
    public void takeQuiz(Course course, Quiz quiz) {
        show("Quizzes");
        quizzes.select(course, quiz);
        quizzes.start();
    }

    @Override
    public Companion companion() { return companion; }

    private static final String[] STROLL_LINES = {"Just stretching my legs!", "Waddle waddle...",
        "Don't forget to drink water!", "You're doing great!", "Learning is a walk in the snow!",
        "Have you reviewed your flashcards?"};

    /** Pip walks across the window, saying the given line or a random one. */
    @Override
    public void stroll(String line) {
        if (!companion.canWalk() || walker.isWalking()) return;
        String says = line != null ? line : STROLL_LINES[random.nextInt(STROLL_LINES.length)];
        com.learnsmart.coach.Mood mood = companion.current() == null ? com.learnsmart.coach.Mood.HAPPY
                : companion.current().mood();
        if (mood == com.learnsmart.coach.Mood.THINKING || mood == com.learnsmart.coach.Mood.WORRIED)
            mood = com.learnsmart.coach.Mood.HAPPY;
        walker.walk(says, mood, random.nextBoolean(), null);
    }

    @Override
    public void timerStatus(String text) {
        timerLabel.setVisible(text != null);
        timerLabel.setText(text == null ? " " : (compact ? "" : "Studying: ") + text);
    }

    @Override
    public void showQuiz(Course course, Quiz quiz) {
        show("Quizzes");
        quizzes.select(course, quiz);
    }
}
