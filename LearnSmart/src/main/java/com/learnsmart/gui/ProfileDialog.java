package com.learnsmart.gui;

import com.learnsmart.app.AppContext;
import com.learnsmart.models.Student;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** The first window: choose a saved profile or create one. */
class ProfileDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final transient AppContext context;
    private final DefaultListModel<Student> model = new DefaultListModel<>();
    private final JList<Student> list = new JList<>(model);
    private transient Student chosen;

    ProfileDialog(AppContext context) {
        super((java.awt.Frame) null, "LearnSmart - choose a profile", true);
        this.context = context;
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new CardRenderer<Student>(Theme.SKY) {
            @Override
            protected String title(Student s) { return s.getName(); }

            @Override
            protected String detail(Student s) {
                return s.getEmail() + "  ·  " + s.getCourses().size() + " courses";
            }
        });
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) open();
            }
        });

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(Theme.padding(20));
        root.add(Widgets.header("Welcome to LearnSmart",
                "Your personal study assistant. Your data is saved on this computer.", Theme.PINK),
                BorderLayout.NORTH);

        JTextField name = new JTextField(18);
        JTextField email = new JTextField(18);
        JComboBox<String> start = new JComboBox<>(new String[]{
                "Courses from my school programme", "The six sample courses", "No courses (I add them myself)"});
        JPanel form = Widgets.transparent(new GridLayout(0, 1, 0, 6));
        form.add(Widgets.label("Name", Theme.BOLD, Theme.INK));
        form.add(name);
        form.add(Widgets.label("Email", Theme.BOLD, Theme.INK));
        form.add(email);
        form.add(Widgets.label("Start with", Theme.BOLD, Theme.INK));
        form.add(start);
        form.add(new PillButton("Create and open", Theme.MINT, () -> {
            try {
                chosen = context.createStudent(name.getText(), email.getText(), start.getSelectedIndex() == 1);
                if (start.getSelectedIndex() == 0) ProgrammeDialog.show(this, context, chosen);
                context.save();
                dispose();
            } catch (IllegalArgumentException ex) {
                Widgets.error(this, ex.getMessage());
            }
        }));

        JPanel cards = Widgets.transparent(new GridLayout(1, 2, 14, 0));
        cards.add(Widgets.card("Saved profiles", Widgets.scroll(list),
                new PillButton("Delete", Theme.DANGER, true, this::delete)));
        cards.add(Widgets.card("New profile", form));
        root.add(cards, BorderLayout.CENTER);

        JPanel bottom = Widgets.transparent(new BorderLayout());
        bottom.add(Widgets.row(new PillButton("Reset demo student", Theme.PEACH, true, () -> {
            if (Widgets.confirm(this, "Recreate the demo student with its original data?")) {
                chosen = context.resetDemoStudent();
                dispose();
            }
        })), BorderLayout.WEST);
        bottom.add(Widgets.row(new PillButton("Exit", Theme.LINE, true, this::dispose),
                new PillButton("Open profile", Theme.SKY, this::open)), BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        reload();
        setMinimumSize(new Dimension(Theme.px(720), Theme.px(480)));
        pack();
        setLocationRelativeTo(null);
        list.setBorder(BorderFactory.createEmptyBorder());
    }

    private void reload() {
        model.clear();
        context.registry().getStudents().forEach(model::addElement);
        if (!model.isEmpty()) list.setSelectedIndex(0);
    }

    private void open() {
        Student selected = list.getSelectedValue();
        if (selected == null) {
            Widgets.error(this, "Choose a profile, or create one.");
            return;
        }
        context.selectStudent(selected);
        chosen = selected;
        dispose();
    }

    private void delete() {
        Student selected = list.getSelectedValue();
        if (selected != null && Widgets.confirm(this,
                "Delete " + selected.getName() + " and all their data?")) {
            context.deleteStudent(selected);
            reload();
        }
    }

    /** Shows the dialog and returns the opened profile, or null if the user exits. */
    Student choose() {
        setVisible(true);
        return chosen;
    }
}
