package com.learnsmart.gui;

import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.LearningGoal;
import com.learnsmart.models.ScoreGoal;
import com.learnsmart.models.StudentProgress;
import com.learnsmart.models.StudyTimeGoal;
import com.learnsmart.models.StudySession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/** Dashboard tiles, goals with progress bars, course table and study sessions. */
class ProgressPage extends Page {
    private static final long serialVersionUID = 1L;

    private final JLabel studyTime = big();
    private final JLabel goalsDone = big();
    private final JLabel average = big();
    private final JLabel quizzesTaken = big();
    private final JLabel streak = big();
    private final transient com.learnsmart.services.Achievements achievements = new com.learnsmart.services.Achievements();
    private final transient com.learnsmart.services.ExamPlanner planner = new com.learnsmart.services.ExamPlanner();
    private final JPanel badges = Widgets.transparent(new java.awt.GridLayout(0, 2, 8, 8));
    private final JLabel sessionGoals = Widgets.label(" ", Theme.BOLD, Theme.INK);
    private final DefaultListModel<Course> examCourses = new DefaultListModel<>();
    private final JList<Course> examList = new JList<>(examCourses);
    private final JTextArea plan = Widgets.textArea();
    private final DefaultListModel<LearningGoal> goals = new DefaultListModel<>();
    private final JList<LearningGoal> goalList = new JList<>(goals);
    private final DefaultListModel<StudySession> sessions = new DefaultListModel<>();
    private final JList<StudySession> sessionList = new JList<>(sessions);
    private final DefaultTableModel table = new DefaultTableModel(
            new String[]{"Code", "Course", "Study", "Taken", "Score"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };

    ProgressPage(Shell shell) {
        super(shell, "Progress and goals", "See how far you are, set goals and log your study time.",
                Theme.PEACH);
        JPanel tiles = Widgets.transparent(new ResponsiveLayouts.Grid(Theme.px(170), Theme.px(12)));
        tiles.add(tile("Study time", studyTime, Theme.MINT));
        tiles.add(tile("Study streak", streak, Theme.PEACH));
        tiles.add(tile("Goals completed", goalsDone, Theme.SKY));
        tiles.add(tile("Average goal progress", average, Theme.PINK));
        tiles.add(tile("Quizzes taken", quizzesTaken, Theme.tint(Theme.SKY, 0.3)));

        goalList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        goalList.setCellRenderer(new GoalRenderer());
        RoundedPanel goalCard = Widgets.card("Goals", Widgets.scroll(goalList),
                new PillButton("Add goal", Theme.PEACH, this::addGoal),
                new PillButton("Edit", Theme.PEACH, true, this::editGoal),
                new PillButton("Delete", Theme.DANGER, true, this::deleteGoal));

        JTable courses = new JTable(table);
        courses.setRowHeight(Theme.px(28));
        courses.setShowGrid(false);
        courses.setFillsViewportHeight(true);
        courses.getTableHeader().setFont(Theme.BOLD);
        int[] widths = {80, 230, 70, 60, 75};
        for (int i = 0; i < widths.length; i++)
            courses.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        RoundedPanel courseCard = Widgets.card("Courses", Widgets.scroll(courses));

        sessionList.setCellRenderer(new CardRenderer<StudySession>(Theme.MINT) {
            @Override
            protected String title(StudySession s) { return s.getCourse().getCode() + " · " + s.getTopic(); }

            @Override
            protected String detail(StudySession s) { return s.getDate().toString(); }

            @Override
            protected String tag(StudySession s) { return s.getDurationMinutes() + " min"; }
        });
        RoundedPanel sessionCard = Widgets.card(null, Widgets.scroll(sessionList),
                new PillButton("Record", Theme.MINT, this::recordSession),
                new PillButton("Delete", Theme.DANGER, true, this::deleteSession),
                new PillButton("History", Theme.SKY, true, this::showHistory));
        sessionCard.add(sessionGoals, BorderLayout.SOUTH);

        examList.setCellRenderer(new CardRenderer<Course>(Theme.PEACH) {
            @Override
            protected String title(Course c) { return c.getCode(); }

            @Override
            protected String detail(Course c) { return c.getExamDate().map(d -> "Exam on " + d).orElse("No exam date"); }

            @Override
            protected String tag(Course c) {
                long days = planner.daysLeft(c, java.time.LocalDate.now());
                return days < 0 ? null : days == 0 ? "today" : days + " days";
            }
        });
        examList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showPlan(); });
        JPanel exams = Widgets.split(Widgets.scroll(examList), 0.4, Widgets.scroll(plan));
        RoundedPanel examCard = Widgets.card(null, exams,
                new PillButton("Set exam date", Theme.PEACH, this::setExamDate));

        RoundedPanel badgeCard = Widgets.card(null, Widgets.scroll(badges));

        javax.swing.JTabbedPane right = new javax.swing.JTabbedPane();
        right.setFont(Theme.BOLD);
        right.addTab("Courses", courseCard);
        right.addTab("Study sessions", sessionCard);
        right.addTab("Exams", examCard);
        right.addTab("Badges", badgeCard);
        JPanel lower = Widgets.split(goalCard, 0.5, right);
        JPanel body = Widgets.transparent(new BorderLayout(0, 16));
        body.add(tiles, BorderLayout.NORTH);
        body.add(lower, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private static JLabel big() { return Widgets.label("", Theme.font(java.awt.Font.BOLD, 26), Theme.INK); }

    private static JPanel tile(String title, JLabel value, Color color) {
        RoundedPanel tile = new RoundedPanel(new BorderLayout(), color, null, 20);
        tile.add(Widgets.label(title, Theme.BODY, Theme.INK), BorderLayout.NORTH);
        tile.add(value, BorderLayout.CENTER);
        return tile;
    }

    @Override
    public void refresh() {
        var student = student();
        var tracker = context().tracker();
        studyTime.setText(formatMinutes(tracker.totalStudyMinutes(student)));
        goalsDone.setText(tracker.completedGoals(student) + " / " + student.getProgress().getGoals().size());
        average.setText(String.format(Locale.ROOT, "%.0f%%", tracker.averageGoalProgress(student)));
        quizzesTaken.setText(String.valueOf(student.getProgress().getAttempts().size()));
        int days = achievements.streak(student, java.time.LocalDate.now());
        streak.setText(days + (days == 1 ? " day" : " days"));
        int[] goalsReached = achievements.sessionGoals(student);
        sessionGoals.setText("Session goals reached: " + goalsReached[0] + " of " + goalsReached[1]);
        badges.removeAll();
        for (var badge : achievements.badges(student, java.time.LocalDate.now())) {
            RoundedPanel b = new RoundedPanel(new BorderLayout(), badge.earned() ? Theme.MINT
                    : Theme.tint(Theme.LINE, 0.4), null, 16);
            b.add(Widgets.label((badge.earned() ? "\u2605 " : "") + badge.name(), Theme.BOLD,
                    badge.earned() ? Theme.INK : Theme.MUTED), BorderLayout.NORTH);
            b.add(Widgets.label(badge.description(), Theme.SMALL, Theme.MUTED), BorderLayout.CENTER);
            badges.add(b);
        }
        badges.revalidate();
        Course examChosen = examList.getSelectedValue();
        examCourses.clear();
        student.getCourses().forEach(examCourses::addElement);
        if (examChosen != null && examCourses.contains(examChosen)) examList.setSelectedValue(examChosen, true);
        else if (!examCourses.isEmpty()) examList.setSelectedIndex(0);

        LearningGoal goal = goalList.getSelectedValue();
        goals.clear();
        student.getProgress().getGoals().forEach(goals::addElement);
        if (goal != null && goals.contains(goal)) goalList.setSelectedValue(goal, true);

        table.setRowCount(0);
        for (Course course : student.getCourses())
            table.addRow(new Object[]{course.getCode(), course.getName(),
                    tracker.studyMinutes(student, course) + " min",
                    tracker.quizzesTaken(student, course) + " of " + course.getQuizzes().size(),
                    TextReports.courseScore(context(), course)});

        sessions.clear();
        student.getProgress().getSessions().stream()
                .sorted(Comparator.comparing(StudySession::getDate).reversed())
                .forEach(sessions::addElement);
    }

    private static String formatMinutes(int minutes) {
        return minutes < 60 ? minutes + " min" : minutes / 60 + " h " + minutes % 60 + " min";
    }

    /** Each goal as a card with a progress bar. Score goals are pink, time goals mint. */
    private class GoalRenderer implements ListCellRenderer<LearningGoal> {
        @Override
        public Component getListCellRendererComponent(JList<? extends LearningGoal> list,
                LearningGoal goal, int index, boolean selected, boolean focused) {
            StudentProgress progress = student().getProgress();
            Color color = goal instanceof ScoreGoal ? Theme.PINK : Theme.MINT;
            RoundedPanel card = new RoundedPanel(new BorderLayout(0, 6),
                    selected ? Theme.tint(color, 0.35) : Theme.tint(color, 0.8),
                    selected ? Theme.darker(color, 0.8) : null, 16);
            JPanel top = Widgets.transparent(new BorderLayout(8, 0));
            top.add(Widgets.label(goal.getDescription(), Theme.BOLD, Theme.INK), BorderLayout.CENTER);
            top.add(Widgets.chip(goal.isCompleted(progress) ? "Completed" : goal.getKind(),
                    goal.isCompleted(progress) ? Theme.MINT : color), BorderLayout.EAST);
            card.add(top, BorderLayout.NORTH);
            ProgressBar bar = new ProgressBar(color, goal.percentComplete(progress));
            card.add(bar, BorderLayout.CENTER);
            card.add(Widgets.label(goal.getCourse().getCode() + " · " + goal.format(goal.measure(progress))
                    + " of " + goal.format(goal.getTarget()), Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
            JPanel outer = CardRenderer.narrow();
            outer.setBackground(list.getBackground());
            outer.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            outer.add(card);
            return outer;
        }
    }

    // ---------- goals ----------

    private boolean hasCourses() {
        if (!student().getCourses().isEmpty()) return true;
        Widgets.error(this, "Add or import a course first.");
        return false;
    }

    private JComboBox<Course> courseBox() {
        JComboBox<Course> box = new JComboBox<>();
        student().getCourses().forEach(box::addItem);
        return box;
    }

    private void addGoal() {
        if (!hasCourses()) return;
        JComboBox<String> kind = new JComboBox<>(new String[]{"Reach a quiz score (%)",
                "Study for a number of minutes"});
        JComboBox<Course> course = courseBox();
        JTextField description = new JTextField(26);
        JSpinner target = new JSpinner(new SpinnerNumberModel(80, 1, StudyTimeGoal.MAX_MINUTES, 5));
        kind.addActionListener(e -> target.setValue(kind.getSelectedIndex() == 0 ? 80 : 120));
        if (!Widgets.form(this, "Add goal", "Kind", kind, "Course", course,
                "Description", description, "Target", target)) return;
        int value = (Integer) target.getValue();
        Course chosen = (Course) course.getSelectedItem();
        change(() -> {
            LearningGoal goal = kind.getSelectedIndex() == 0
                    ? new ScoreGoal(description.getText(), chosen, value)
                    : new StudyTimeGoal(description.getText(), chosen, value);
            if (!student().addLearningGoal(goal))
                throw new IllegalArgumentException("A goal with that description already exists.");
        });
    }

    private LearningGoal selectedGoal() {
        LearningGoal goal = goalList.getSelectedValue();
        if (goal == null) Widgets.error(this, "Select a goal first.");
        return goal;
    }

    private void editGoal() {
        LearningGoal goal = selectedGoal();
        if (goal == null) return;
        JTextField description = new JTextField(goal.getDescription(), 26);
        JSpinner target = new JSpinner(new SpinnerNumberModel((int) goal.getTarget(), 1,
                StudyTimeGoal.MAX_MINUTES, 5));
        if (Widgets.form(this, "Edit goal (" + goal.getKind() + ", " + goal.getCourse().getCode() + ")",
                "Description", description, "Target (" + goal.getUnit() + ")", target))
            change(() -> student().editGoal(goal, description.getText(), (Integer) target.getValue()));
    }

    private void deleteGoal() {
        LearningGoal goal = selectedGoal();
        if (goal != null && Widgets.confirm(this, "Delete the goal \"" + goal.getDescription() + "\"?"))
            change(() -> student().removeGoal(goal));
    }

    // ---------- sessions ----------

    private void recordSession() {
        if (!hasCourses()) return;
        JComboBox<Course> course = courseBox();
        JTextField topic = new JTextField(20);
        JSpinner minutes = new JSpinner(new SpinnerNumberModel(30, 1, 1440, 5));
        JTextField date = new JTextField(LocalDate.now().toString());
        if (!Widgets.form(this, "Record study session", "Course", course, "Topic", topic,
                "Minutes", minutes, "Date (YYYY-MM-DD)", date)) return;
        try {
            LocalDate day = LocalDate.parse(date.getText().trim());
            change(() -> student().addStudySession(new StudySession(day, (Integer) minutes.getValue(),
                    (Course) course.getSelectedItem(), topic.getText())));
        } catch (DateTimeParseException ex) {
            Widgets.error(this, "Use the date format YYYY-MM-DD.");
        }
    }

    private void deleteSession() {
        StudySession session = sessionList.getSelectedValue();
        if (session == null) {
            Widgets.error(this, "Select a session first.");
            return;
        }
        if (Widgets.confirm(this, "Delete this study session?"))
            change(() -> student().removeStudySession(session));
    }

    private void showHistory() {
        JTextArea area = Widgets.textArea();
        Widgets.setText(area, TextReports.history(context()));
        JScrollPane pane = Widgets.scroll(area);
        pane.setPreferredSize(new Dimension(Theme.px(620), Theme.px(360)));
        javax.swing.JOptionPane.showMessageDialog(this, pane, "History",
                javax.swing.JOptionPane.PLAIN_MESSAGE);
    }

    // ---------- exams ----------

    private void showPlan() {
        Course course = examList.getSelectedValue();
        if (course == null) {
            Widgets.setText(plan, "");
            return;
        }
        var days = planner.plan(student(), course, java.time.LocalDate.now());
        if (days.isEmpty()) {
            Widgets.setText(plan, course.getExamDate().isEmpty()
                    ? "Set the exam date of " + course.getCode() + " to get a revision plan."
                    : "The exam date has passed or is today. Good luck!");
            return;
        }
        StringBuilder text = new StringBuilder("REVISION PLAN FOR " + course.getCode() + "\n");
        java.time.format.DateTimeFormatter format = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH);
        for (var day : days) {
            text.append("\n").append(day.date().format(format)).append("\n");
            day.tasks().forEach(t -> text.append("  - ").append(t).append("\n"));
        }
        Widgets.setText(plan, text.toString());
    }

    private void setExamDate() {
        Course course = examList.getSelectedValue();
        if (course == null) return;
        JTextField date = new JTextField(course.getExamDate().map(Object::toString).orElse(""), 12);
        if (!Widgets.form(this, "Exam date of " + course.getCode() + " (empty = none)", "Date (YYYY-MM-DD)", date))
            return;
        try {
            String text = date.getText().trim();
            course.setExamDate(text.isEmpty() ? null : LocalDate.parse(text));
            shell.changed();
            refresh();
            showPlan();
        } catch (DateTimeParseException ex) {
            Widgets.error(this, "Use the date format YYYY-MM-DD.");
        }
    }
}
