package com.learnsmart.gui;

import com.learnsmart.app.AppContext;
import com.learnsmart.catalog.CatalogEntry;
import com.learnsmart.catalog.Programme;
import com.learnsmart.catalog.ProgrammeChoice;
import com.learnsmart.models.Course;
import com.learnsmart.models.Student;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Adds real courses from a school programme: choose the level and semester and,
 * from the level where they are chosen, the major and the minor. The rules are
 * checked by Programme.validate, and the semester's courses are listed to tick.
 */
class ProgrammeDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String NONE = "-";

    private final transient AppContext context;
    private final transient Student student;
    private final JComboBox<Programme> school = new JComboBox<>();
    private final JComboBox<String> level = new JComboBox<>();
    private final JComboBox<String> semester = new JComboBox<>();
    private final JComboBox<String> major = new JComboBox<>();
    private final JComboBox<String> minor = new JComboBox<>();
    private final JLabel message = Widgets.label(" ", Theme.BOLD, new java.awt.Color(0xB00020));
    private final JPanel list = Widgets.transparent(null);
    private final Map<JCheckBox, CatalogEntry> boxes = new LinkedHashMap<>();
    private final PillButton add = new PillButton("Add courses", Theme.MINT, this::addCourses);
    private transient List<Course> added = List.of();
    private boolean filling;

    private ProgrammeDialog(Component parent, AppContext context, Student student) {
        super(parent == null ? null : SwingUtilities.getWindowAncestor(parent),
                "Add courses from a programme", ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.student = student;
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        context.catalog().getProgrammes().forEach(school::addItem);
        school.addActionListener(e -> fillChoices());
        for (JComboBox<String> box : List.of(level, semester, major, minor))
            box.addActionListener(e -> { if (!filling) showCourses(); });

        JPanel form = Widgets.transparent(new GridBagLayout());
        int row = 0;
        row = add(form, row, "School", school);
        row = add(form, row, "Level", level);
        row = add(form, row, "Semester", semester);
        row = add(form, row, "Major", major);
        add(form, row, "Minor", minor);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(Theme.padding(18));
        root.add(Widgets.header("Courses from your programme",
                "Choose where you are; tick the courses you take this semester.", Theme.MINT), BorderLayout.NORTH);
        JPanel center = Widgets.transparent(new BorderLayout(14, 0));
        center.add(Widgets.card("Your programme", form), BorderLayout.WEST);
        RoundedPanel courses = Widgets.card("Courses", Widgets.scroll(list));
        courses.add(message, BorderLayout.SOUTH);
        center.add(courses, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);
        JPanel buttons = Widgets.transparent(new BorderLayout());
        buttons.add(Widgets.label("Course names and codes come from the school's handbook.",
                Theme.SMALL, Theme.MUTED), BorderLayout.WEST);
        buttons.add(Widgets.row(new PillButton("Cancel", Theme.LINE, true, this::dispose), add), BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        fillChoices();
        setSize(Theme.px(900), Theme.px(600));
        setLocationRelativeTo(parent);
    }

    /** Shows the dialog and returns the courses that were added (possibly none). */
    static List<Course> show(Component parent, AppContext context, Student student) {
        if (context.catalog().getProgrammes().isEmpty()) {
            Widgets.error(parent, "No school programme is included.");
            return List.of();
        }
        ProgrammeDialog dialog = new ProgrammeDialog(parent, context, student);
        dialog.setVisible(true);
        return dialog.added;
    }

    private Programme programme() { return (Programme) school.getSelectedItem(); }

    private void fillChoices() {
        filling = true;
        Programme p = programme();
        level.removeAllItems();
        semester.removeAllItems();
        major.removeAllItems();
        minor.removeAllItems();
        p.getLevels().forEach(level::addItem);
        p.getSemesters().forEach(semester::addItem);
        major.addItem(NONE);
        p.getMajors().forEach((code, name) -> major.addItem(name));
        minor.addItem(NONE);
        p.getMinors().forEach((code, name) -> minor.addItem(name));
        student.getProgrammeChoice().filter(c -> c.school().equals(p.getCode())).ifPresent(c -> {
            level.setSelectedIndex(c.level() - 1);
            semester.setSelectedIndex(c.semester() - 1);
            if (c.major() != null) major.setSelectedItem(p.getMajors().get(c.major()));
            if (c.minor() != null) minor.setSelectedItem(p.getMinors().get(c.minor()));
        });
        filling = false;
        showCourses();
    }

    private ProgrammeChoice choice() {
        Programme p = programme();
        return new ProgrammeChoice(p.getCode(), level.getSelectedIndex() + 1, semester.getSelectedIndex() + 1,
                codeOf(p.getMajors(), (String) major.getSelectedItem()),
                codeOf(p.getMinors(), (String) minor.getSelectedItem()));
    }

    private static String codeOf(Map<String, String> names, String name) {
        return names.entrySet().stream().filter(e -> e.getValue().equals(name))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    private void showCourses() {
        Programme p = programme();
        boolean needed = p.needsMajorAndMinor(level.getSelectedIndex() + 1);
        major.setEnabled(needed);
        minor.setEnabled(needed);
        list.removeAll();
        boxes.clear();
        try {
            ProgrammeChoice c = choice();
            List<CatalogEntry> entries = p.coursesFor(c);
            message.setText(" ");
            for (CatalogEntry entry : entries) {
                boolean followed = student.getCourses().stream()
                        .anyMatch(course -> course.getCode().equalsIgnoreCase(entry.code()));
                JCheckBox box = new JCheckBox(entry.label() + (followed ? "  (already added)" : ""),
                        !entry.optional() && !followed);
                box.setOpaque(false);
                box.setEnabled(!followed);
                box.addActionListener(e -> updateButton());
                boxes.put(box, entry);
                list.add(box);
            }
        } catch (IllegalArgumentException ex) {
            message.setText(ex.getMessage());
        }
        updateButton();
        list.revalidate();
        list.repaint();
    }

    private void updateButton() {
        long ticked = boxes.keySet().stream().filter(JCheckBox::isSelected).count();
        add.setText("Add " + ticked + " course" + (ticked == 1 ? "" : "s"));
        add.setEnabled(ticked > 0);
    }

    private void addCourses() {
        List<CatalogEntry> chosen = new ArrayList<>();
        boxes.forEach((box, entry) -> { if (box.isSelected()) chosen.add(entry); });
        try {
            added = context.catalog().addCourses(student, programme(), choice(), chosen);
            context.save();
            dispose();
        } catch (IllegalArgumentException ex) {
            message.setText(ex.getMessage());
        }
    }

    private static int add(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 8);
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        form.add(Widgets.label(label, Theme.BOLD, Theme.INK), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
        return row + 1;
    }
}
