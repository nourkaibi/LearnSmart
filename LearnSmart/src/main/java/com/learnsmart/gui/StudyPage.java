package com.learnsmart.gui;

import com.learnsmart.focus.PomodoroListener;
import com.learnsmart.focus.PomodoroTimer;
import com.learnsmart.models.Course;
import com.learnsmart.models.StudySession;
import com.learnsmart.services.Achievements;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;

/**
 * "Study with me": plan a session with a goal, then focus with a Pomodoro timer
 * (50 minutes of study, 10 minutes of break). Every focus block is saved as a
 * study session, so goals and the dashboard update by themselves.
 */
class StudyPage extends Page implements PomodoroListener {
    private static final long serialVersionUID = 1L;

    private final transient Companion companion;
    private final transient PomodoroTimer timer = new PomodoroTimer();
    private final Timer clock = new Timer(1000, e -> timer.tick());
    private final JComboBox<Course> course = new JComboBox<>();
    private final JComboBox<String> topic = new JComboBox<>();
    private final JTextField goal = new JTextField(24);
    private final JSpinner focusMinutes = new JSpinner(new SpinnerNumberModel(50, 1, 180, 5));
    private final JSpinner breakMinutes = new JSpinner(new SpinnerNumberModel(10, 1, 60, 1));
    private final PillButton start = new PillButton("Start studying", Theme.SKY, this::begin);
    private final PillButton pause = new PillButton("Pause", Theme.SKY, true, this::pauseOrResume);
    private final PillButton skip = new PillButton("Skip", Theme.PEACH, true, timer::skip);
    private final PillButton stop = new PillButton("Stop", Theme.DANGER, true, this::finish);
    private final TimerRing ring = new TimerRing();
    private final JLabel goalLabel = Widgets.label(" ", Theme.HEADING, Theme.INK);
    private final JLabel roundsLabel = Widgets.label(" ", Theme.BODY, Theme.MUTED);
    private final JLabel today = Widgets.label(" ", Theme.BOLD, Theme.INK);
    private final DefaultListModel<StudySession> todayModel = new DefaultListModel<>();
    private final transient List<StudySession> run = new ArrayList<>();
    private transient Course runCourse;
    private String runTopic;
    private String runGoal;
    private boolean refreshing;

    StudyPage(Shell shell, Companion companion) {
        super(shell, "Study with me", "Set a goal, then focus for 50 minutes and rest for 10. Pip keeps you company.",
                Theme.SKY);
        this.companion = companion;
        timer.addListener(this);
        topic.setEditable(true);
        course.addActionListener(e -> { if (!refreshing) fillTopics(); });

        JPanel form = Widgets.transparent(new GridBagLayout());
        int row = 0;
        row = field(form, row, "Course", course);
        row = field(form, row, "Topic", topic);
        row = field(form, row, "My goal", goal);
        goal.setToolTipText("For example: finish Lecture 3, summarise chapter 2, or get 80% on the SQL quiz.");
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = row++;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(Widgets.label("e.g. finish Lecture 3, or get 80% on a quiz", Theme.SMALL, Theme.MUTED), c);
        row = field(form, row, "Focus (min)", focusMinutes);
        field(form, row, "Break (min)", breakMinutes);
        RoundedPanel plan = Widgets.card("Plan this session", form);
        plan.add(start, BorderLayout.SOUTH);

        JList<StudySession> sessions = new JList<>(todayModel);
        sessions.setCellRenderer(new CardRenderer<StudySession>(Theme.SKY) {
            @Override
            protected String title(StudySession s) {
                return s.getCourse().getCode() + " · " + s.getTopic() + " · " + s.getDurationMinutes() + " min";
            }

            @Override
            protected String detail(StudySession s) { return s.getGoal().map(g -> "Goal: " + g).orElse(""); }

            @Override
            protected String tag(StudySession s) {
                return s.getGoalReached().map(r -> r ? "Reached" : "Not reached").orElse(null);
            }

            @Override
            protected java.awt.Color tagColor(StudySession s) {
                return s.getGoalReached().orElse(false) ? Theme.MINT : Theme.PEACH;
            }
        });
        RoundedPanel todayCard = Widgets.card("Today", Widgets.scroll(sessions));
        todayCard.add(today, BorderLayout.NORTH);

        JPanel left = Widgets.transparent(new BorderLayout(0, Theme.px(16)));
        left.add(plan, BorderLayout.NORTH);
        left.add(todayCard, BorderLayout.CENTER);

        JPanel timerArea = Widgets.transparent(new BorderLayout(0, Theme.px(10)));
        JPanel top = Widgets.transparent(new GridLayout(2, 1));
        top.add(goalLabel);
        top.add(roundsLabel);
        timerArea.add(top, BorderLayout.NORTH);
        timerArea.add(ring, BorderLayout.CENTER);
        JPanel controls = Widgets.transparent(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, Theme.px(10), 0));
        controls.add(pause);
        controls.add(skip);
        controls.add(stop);
        timerArea.add(controls, BorderLayout.SOUTH);
        RoundedPanel timerCard = Widgets.card(null, timerArea);
        timerCard.add(new PenguinPanel(companion, 110, 260, () -> companion.remind(student())), BorderLayout.SOUTH);

        add(Widgets.split(Widgets.column(left), 0.42, timerCard), BorderLayout.CENTER);
        updateControls();
        showTimer();
    }

    private static int field(JPanel form, int row, String label, JComponent input) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 0, 4, 8);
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
        Object chosen = course.getSelectedItem();
        course.removeAllItems();
        student().getCourses().forEach(course::addItem);
        if (chosen != null && student().getCourses().contains(chosen)) course.setSelectedItem(chosen);
        refreshing = false;
        fillTopics();
        showToday();
    }

    private void fillTopics() {
        Object typed = topic.getEditor().getItem();
        topic.removeAllItems();
        Course chosen = (Course) course.getSelectedItem();
        if (chosen != null) {
            chosen.getLectures().forEach(l -> topic.addItem(l.getDisplayTitle()));
            chosen.getTopics().stream().filter(t -> !t.startsWith("Lecture ")).forEach(topic::addItem);
        }
        if (typed != null && !typed.toString().isBlank()) topic.setSelectedItem(typed);
    }

    private void showToday() {
        Achievements a = new Achievements();
        LocalDate day = LocalDate.now();
        todayModel.clear();
        student().getProgress().getSessions().stream().filter(s -> s.getDate().equals(day))
                .forEach(todayModel::addElement);
        int[] goals = a.sessionGoals(student());
        int streak = a.streak(student(), day);
        today.setText("<html>" + a.minutesOn(student(), day) + " min today  ·  " + streak + "-day streak  ·  goals reached "
                + goals[0] + "/" + goals[1] + "</html>");
    }

    // ---------- the run ----------

    private void begin() {
        Course chosen = (Course) course.getSelectedItem();
        String subject = String.valueOf(topic.getEditor().getItem()).trim();
        if (chosen == null) {
            Widgets.error(this, "Add a course first.");
            return;
        }
        if (subject.isEmpty()) subject = "General revision";
        runCourse = chosen;
        runTopic = subject;
        runGoal = goal.getText().trim();
        run.clear();
        try {
            timer.start((Integer) focusMinutes.getValue(), (Integer) breakMinutes.getValue());
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, ex.getMessage());
            return;
        }
        clock.start();
        companion.say(companion.coach().focusStarted(runGoal));
        companion.setQuiet(true);
    }

    private void pauseOrResume() {
        if (timer.isPaused()) timer.resume();
        else timer.pause();
    }

    private void finish() {
        if (!timer.isActive()) return;
        timer.stop();
        clock.stop();
        companion.setQuiet(false);
        askAboutGoal();
    }

    /** At the end, the student says whether the session goal was reached. */
    private void askAboutGoal() {
        if (run.isEmpty() || runGoal.isEmpty()) {
            showToday();
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Did you reach your goal?\n\"" + runGoal + "\"",
                "Session finished", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        boolean reached = answer == JOptionPane.YES_OPTION;
        run.forEach(s -> s.setGoalReached(reached));
        shell.changed();
        companion.say(companion.coach().goalResult(reached));
        showToday();
    }

    @Override
    public void changed(PomodoroTimer t) {
        showTimer();
        updateControls();
        shell.timerStatus(t.isActive() ? t.getStateLabel() + " " + t.getClock() : null);
    }

    @Override
    public void focusDone(PomodoroTimer t, int minutes, boolean finished) {
        StudySession session = new StudySession(LocalDate.now(), minutes, runCourse, runTopic, runGoal);
        if (student().addStudySession(session)) run.add(session);
        shell.changed();
        showToday();
        if (finished) {
            Chime.play(Chime.Tune.FOCUS_DONE);
            companion.say(companion.coach().focusFinished(minutes));
            shell.stroll("Break time! Let's stretch!");
            notice("Focus block done! Take a " + t.getBreakMinutes() + "-minute break.");
        }
    }

    @Override
    public void breakDone(PomodoroTimer t) {
        Chime.play(Chime.Tune.BREAK_DONE);
        companion.say(companion.coach().breakFinished());
        notice("Break's over. Let's start the next round!");
    }

    /** A message that does not stop the timer, and brings the window to the front. */
    private void notice(String text) {
        java.awt.Window window = javax.swing.SwingUtilities.getWindowAncestor(this);
        if (window != null) window.toFront();
        JOptionPane pane = new JOptionPane(text, JOptionPane.INFORMATION_MESSAGE);
        javax.swing.JDialog dialog = pane.createDialog(this, "Study with me");
        dialog.setModal(false);
        dialog.setVisible(true);
    }

    private void showTimer() {
        boolean focus = timer.isFocus();
        String clockText = timer.isActive() ? timer.getClock()
                : String.format("%02d:00", (Integer) focusMinutes.getValue());
        ring.show(timer.getProgress(), clockText, timer.getStateLabel(),
                !timer.isActive() ? Theme.SKY : focus ? Theme.MINT : Theme.PEACH);
        goalLabel.setText(timer.isActive() ? (runGoal.isEmpty() ? runTopic : "Goal: " + runGoal)
                : "Plan your session, then press Start");
        roundsLabel.setText(timer.isActive() ? runCourse.getCode() + " · " + runTopic + " · rounds done: "
                + timer.getRoundsDone() : " ");
    }

    private void updateControls() {
        boolean active = timer.isActive();
        start.setEnabled(!active);
        pause.setEnabled(active);
        skip.setEnabled(active);
        stop.setEnabled(active);
        pause.setText(timer.isPaused() ? "Resume" : "Pause");
        skip.setText(timer.isFocus() ? "End block" : "Skip break");
        for (JComponent input : new JComponent[]{course, topic, goal, focusMinutes, breakMinutes})
            input.setEnabled(!active);
    }
}
