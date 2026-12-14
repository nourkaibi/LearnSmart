package com.learnsmart.gui;

import com.learnsmart.models.Course;
import com.learnsmart.models.Lecture;
import com.learnsmart.models.MindMap;
import com.learnsmart.models.MindMapNode;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Mind maps of a course: made by the AI from a lecture, or drawn by the student. */
class MindMapsPage extends Page {
    private static final long serialVersionUID = 1L;

    private final JComboBox<Course> course = new JComboBox<>();
    private final DefaultListModel<MindMap> maps = new DefaultListModel<>();
    private final JList<MindMap> list = new JList<>(maps);
    private final MindMapCanvas canvas = new MindMapCanvas(() -> shell.changed(), this::rename);
    private final JLabel busy = Widgets.label(" ", Theme.SMALL, Theme.MUTED);
    private final PillButton generate = new PillButton("Make with AI", Theme.PINK, this::generate);
    private boolean refreshing;

    MindMapsPage(Shell shell) {
        super(shell, "Mind maps", "See a lecture at a glance. Let the AI draw it, or build your own.", Theme.MINT);
        course.addActionListener(e -> { if (!refreshing) showMaps(null); });
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) canvas.setMap(list.getSelectedValue()); });
        list.setCellRenderer(new CardRenderer<MindMap>(Theme.MINT) {
            @Override
            protected String title(MindMap m) { return m.getTitle(); }

            @Override
            protected String detail(MindMap m) { return m.getRoot().size() + " ideas · " + m.getCreated(); }

            @Override
            protected String tag(MindMap m) { return m.isGenerated() ? "AI" : "Mine"; }

            @Override
            protected java.awt.Color tagColor(MindMap m) { return m.isGenerated() ? Theme.PINK : Theme.PEACH; }
        });

        JPanel top = Widgets.transparent(new BorderLayout(0, 8));
        top.add(Widgets.label("Course", Theme.BOLD, Theme.INK), BorderLayout.NORTH);
        top.add(course, BorderLayout.CENTER);
        JPanel listArea = Widgets.transparent(new BorderLayout(0, 10));
        listArea.add(top, BorderLayout.NORTH);
        listArea.add(Widgets.scroll(list), BorderLayout.CENTER);
        RoundedPanel left = Widgets.card("Mind maps", listArea);
        JPanel buttons = Widgets.transparent(new GridLayout(2, 2, 6, 6));
        buttons.add(generate);
        buttons.add(new PillButton("New (mine)", Theme.MINT, this::create));
        buttons.add(new PillButton("Save picture", Theme.SKY, true, this::savePicture));
        buttons.add(new PillButton("Delete", Theme.DANGER, true, this::delete));
        JPanel south = Widgets.transparent(new BorderLayout(0, 6));
        south.add(buttons, BorderLayout.CENTER);
        south.add(busy, BorderLayout.SOUTH);
        left.add(south, BorderLayout.SOUTH);

        RoundedPanel board = Widgets.card(null, canvas,
                new PillButton("Add idea", Theme.MINT, this::addIdea),
                new PillButton("Rename", Theme.MINT, true, () -> rename(canvas.getSelected())),
                new PillButton("Colour", Theme.PEACH, true, canvas::nextColor),
                new PillButton("Tidy up", Theme.SKY, true, this::tidy),
                new PillButton("Remove", Theme.DANGER, true, this::removeIdea));
        board.add(Widgets.label("Click an idea to select it, drag to move it with its branch, double-click to rename.",
                Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
        add(Widgets.split(left, 0.28, board), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        refreshing = true;
        Object chosen = course.getSelectedItem();
        course.removeAllItems();
        student().getCourses().forEach(course::addItem);
        if (chosen != null && student().getCourses().contains(chosen)) course.setSelectedItem(chosen);
        refreshing = false;
        showMaps(list.getSelectedValue());
    }

    private Course course() { return (Course) course.getSelectedItem(); }

    private void showMaps(MindMap keep) {
        maps.clear();
        if (course() != null) course().getMindMaps().forEach(maps::addElement);
        if (keep != null && maps.contains(keep)) list.setSelectedValue(keep, true);
        else if (!maps.isEmpty()) list.setSelectedIndex(maps.size() - 1);
        else canvas.setMap(null);
    }

    private void create() {
        Course c = course();
        if (c == null) {
            Widgets.error(this, "Add a course first.");
            return;
        }
        JTextField idea = new JTextField(24);
        if (!Widgets.form(this, "New mind map", "Main idea", idea)) return;
        if (change(() -> c.addMindMap(new MindMap(new MindMapNode(idea.getText()), false))))
            list.setSelectedIndex(maps.size() - 1);
    }

    /** The AI (or the offline helper) draws a mind map of a lecture or of all the course notes. */
    private void generate() {
        Course c = course();
        if (c == null) {
            Widgets.error(this, "Add a course first.");
            return;
        }
        List<Object> sources = new ArrayList<>(c.getLectures());
        sources.add("All notes of " + c.getCode());
        JComboBox<Object> from = new JComboBox<>(sources.toArray());
        if (!Widgets.form(this, "Make a mind map", "From", from)) return;
        Object source = from.getSelectedItem();
        String title = source instanceof Lecture l ? l.getDisplayTitle() : c.getName();
        String text = source instanceof Lecture l ? l.getFullText() : String.join("\n\n",
                c.getResources().stream().map(r -> r.getTitle() + "\n" + r.getContent()).toList());
        if (text.isBlank()) {
            Widgets.error(this, "This course has no notes yet. Import a lecture first.");
            return;
        }
        generate.setEnabled(false);
        busy.setText("Drawing the mind map...");
        context().setAIStatusListener(m -> javax.swing.SwingUtilities.invokeLater(() -> busy.setText(m)));
        Widgets.inBackground(this, () -> context().ai().generateMindMap(title, text), root -> {
            c.addMindMap(new MindMap(root, true));
            shell.changed();
            showMaps(null);
            list.setSelectedIndex(maps.size() - 1);
            if (context().ai().usedFallback())
                Widgets.info(this, "The AI was unavailable, so this map was made from your notes only.\n"
                        + context().ai().getLastProblem());
        }, () -> {
            generate.setEnabled(true);
            busy.setText(" ");
        });
    }

    private MindMap map() { return list.getSelectedValue(); }

    private void addIdea() {
        if (map() == null) {
            Widgets.error(this, "Choose or create a mind map first.");
            return;
        }
        MindMapNode parent = canvas.getSelected() == null ? map().getRoot() : canvas.getSelected();
        JTextField idea = new JTextField(24);
        if (!Widgets.form(this, "Add an idea under \"" + parent.getText() + "\"", "Idea", idea)) return;
        try {
            MindMapNode child = parent.addChild(idea.getText());
            shell.changed();
            canvas.select(child);
            list.repaint();
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, ex.getMessage());
        }
    }

    private void rename(MindMapNode node) {
        if (node == null) return;
        JTextField idea = new JTextField(node.getText(), 24);
        if (!Widgets.form(this, "Rename", "Idea", idea)) return;
        try {
            node.setText(idea.getText());
            shell.changed();
            canvas.repaint();
            list.repaint();
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, ex.getMessage());
        }
    }

    private void removeIdea() {
        MindMapNode node = canvas.getSelected();
        if (map() == null || node == null) return;
        if (node == map().getRoot()) {
            Widgets.error(this, "The main idea cannot be removed. Delete the whole map instead.");
            return;
        }
        if (Widgets.confirm(this, "Remove \"" + node.getText() + "\"" + (node.getChildren().isEmpty() ? "" : " and its "
                + (node.size() - 1) + " ideas") + "?")) {
            map().getRoot().remove(node);
            shell.changed();
            canvas.select(map().getRoot());
            list.repaint();
        }
    }

    private void tidy() {
        if (map() == null) return;
        map().getRoot().resetLayout();
        shell.changed();
        canvas.repaint();
    }

    private void delete() {
        MindMap m = map();
        if (m != null && Widgets.confirm(this, "Delete the mind map \"" + m.getTitle() + "\"?"))
            change(() -> course().removeMindMap(m));
    }

    private void savePicture() {
        if (map() == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(map().getTitle().replaceAll("[^A-Za-z0-9 -]", "").trim() + ".png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            ImageIO.write(canvas.toImage(), "png", chooser.getSelectedFile());
            Widgets.info(this, "Saved.");
        } catch (IOException ex) {
            Widgets.error(this, "The picture could not be saved.");
        }
    }
}
