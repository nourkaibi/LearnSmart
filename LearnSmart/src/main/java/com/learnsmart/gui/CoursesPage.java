package com.learnsmart.gui;

import com.learnsmart.app.TextReports;
import com.learnsmart.data.LectureImporter;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Lecture;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

/**
 * Courses, their lectures (imported from PDF, made of titled parts) and other
 * notes: browse, search, add, edit, delete, import, export, summarise and practise.
 */
class CoursesPage extends Page {
    private static final long serialVersionUID = 1L;
    private static final String OTHER_NOTES = "Other notes";

    private final DefaultListModel<Course> courses = new DefaultListModel<>();
    private final JList<Course> courseList = new JList<>(courses);
    private final DefaultMutableTreeNode root = new DefaultMutableTreeNode("Notes");
    private final DefaultTreeModel treeModel = new DefaultTreeModel(root);
    private final JTree tree = new JTree(treeModel);
    private final JTextArea content = Widgets.textArea();
    private final JTextField search = new JTextField(12);
    private final JPanel readerHead = Widgets.row();
    private final JLabel busy = Widgets.label(" ", Theme.SMALL, Theme.MUTED);
    private final List<PillButton> aiButtons;

    CoursesPage(Shell shell) {
        super(shell, "Courses and lectures",
                "Import your lecture PDFs, read them, and let the AI summarise them and quiz you.", Theme.MINT);
        courseList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        courseList.setCellRenderer(new CardRenderer<Course>(Theme.MINT) {
            @Override
            protected String title(Course c) { return c.getCode(); }

            @Override
            protected String detail(Course c) { return c.getName(); }

            @Override
            protected String tag(Course c) {
                return c.getLectures().size() + " lect. · " + c.getQuizzes().size() + " quiz";
            }

            @Override
            protected java.awt.Color tagColor(Course c) { return Theme.tint(Theme.SKY, 0.2); }
        });
        courseList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showCourse(); });

        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setRowHeight(0);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(new NoteRenderer());
        tree.addTreeSelectionListener(e -> showSelection());
        tree.setBorder(Theme.padding(6));
        search.addActionListener(e -> search());

        RoundedPanel courseCard = Widgets.card("Courses", Widgets.scroll(courseList));
        JPanel courseButtons = Widgets.transparent(new GridLayout(2, 3, 6, 6));
        courseButtons.add(new PillButton("Add", Theme.MINT, this::addCourse));
        courseButtons.add(new PillButton("Edit", Theme.MINT, true, this::editCourse));
        courseButtons.add(new PillButton("Delete", Theme.DANGER, true, this::deleteCourse));
        courseButtons.add(new PillButton("Programme", Theme.PEACH, this::fromProgramme));
        courseButtons.add(new PillButton("Import", Theme.SKY, true, this::importCourses));
        courseButtons.add(new PillButton("Export", Theme.SKY, true, this::exportCourse));
        courseCard.add(courseButtons, BorderLayout.SOUTH);

        PillButton summarise = new PillButton("Summarise", Theme.PINK, this::summarise);
        PillButton practise = new PillButton("Practice quiz", Theme.PINK, true, this::practise);
        aiButtons = List.of(summarise, practise);
        RoundedPanel noteCard = Widgets.card("Lectures and notes", Widgets.scroll(tree),
                search, new PillButton("Search", Theme.SKY, true, this::search));
        JPanel noteButtons = Widgets.transparent(new BorderLayout());
        noteButtons.add(Widgets.row(new PillButton("Import lecture (PDF)", Theme.MINT, this::importLecture),
                new PillButton("Add note", Theme.MINT, true, this::addNote),
                new PillButton("Edit", Theme.MINT, true, this::edit),
                new PillButton("Delete", Theme.DANGER, true, this::delete)), BorderLayout.WEST);
        noteCard.add(noteButtons, BorderLayout.SOUTH);

        RoundedPanel reader = Widgets.card(null, Widgets.scroll(content));
        JPanel readerTop = Widgets.transparent(new BorderLayout());
        readerTop.add(readerHead, BorderLayout.CENTER);
        readerTop.add(Widgets.row(busy, summarise, practise), BorderLayout.EAST);
        reader.add(readerTop, BorderLayout.NORTH);

        JPanel right = Widgets.transparent(new GridLayout(2, 1, 0, 16));
        right.add(noteCard);
        right.add(reader);
        add(Widgets.split(courseCard, 0.32, right), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        Course selected = courseList.getSelectedValue();
        Object chosen = selectedObject();
        courses.clear();
        student().getCourses().forEach(courses::addElement);
        if (selected != null && courses.contains(selected)) courseList.setSelectedValue(selected, true);
        else if (!courses.isEmpty()) courseList.setSelectedIndex(0);
        else showCourse();
        if (chosen != null) select(chosen);
        courseList.repaint();
    }

    // ---------- showing ----------

    private Course course() { return courseList.getSelectedValue(); }

    private void showCourse() {
        Course course = course();
        root.removeAllChildren();
        if (course != null) {
            for (Lecture lecture : course.getLectures()) {
                DefaultMutableTreeNode node = new DefaultMutableTreeNode(lecture);
                lecture.getParts().forEach(p -> node.add(new DefaultMutableTreeNode(p)));
                root.add(node);
            }
            List<LearningResource> loose = course.getLooseNotes();
            if (!loose.isEmpty()) {
                DefaultMutableTreeNode other = new DefaultMutableTreeNode(OTHER_NOTES);
                loose.forEach(n -> other.add(new DefaultMutableTreeNode(n)));
                root.add(other);
            }
        }
        treeModel.reload();
        for (int i = 0; i < tree.getRowCount(); i++) tree.expandRow(i);
        setHead(course == null ? "" : course.getName());
        Widgets.setText(content, course == null ? "Add a course, or add your semester's courses with \"From programme\"."
                : course.getDescription() + "\n\n" + (course.getLectures().isEmpty()
                ? "No lectures yet. Use \"Import lecture (PDF)\" to add your slides or chapter."
                : course.getLectures().size() + " lectures. Select a lecture to summarise it or to make a quiz on it.")
                + (course.getTopics().isEmpty() ? "" : "\n\nTopics: " + String.join(", ", course.getTopics())));
    }

    private Object selectedObject() {
        TreePath path = tree.getSelectionPath();
        return path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    }

    private void select(Object target) {
        for (int i = 0; i < tree.getRowCount(); i++) {
            Object value = ((DefaultMutableTreeNode) tree.getPathForRow(i).getLastPathComponent()).getUserObject();
            if (value == target) {
                tree.setSelectionRow(i);
                tree.scrollRowToVisible(i);
                return;
            }
        }
    }

    private void showSelection() {
        Object value = selectedObject();
        if (value instanceof Lecture lecture) {
            setHead(lecture.getDisplayTitle());
            Widgets.setText(content, lecture.getParts().size() + " parts, from " + lecture.getSourceFile()
                    + "\n\n" + lecture.getFullText());
        } else if (value instanceof LearningResource note) {
            setHead(note.getTitle());
            readerHead.add(Widgets.chip(note.getResourceType(), Theme.tint(Theme.PINK, 0.4)));
            Widgets.setText(content, note.getContent());
        }
    }

    private void setHead(String title) {
        readerHead.removeAll();
        readerHead.add(Widgets.label(title.length() > 60 ? title.substring(0, 57) + "..." : title,
                Theme.HEADING, Theme.INK));
        readerHead.revalidate();
        readerHead.repaint();
    }

    /** Lectures in bold with their number, parts and notes in normal text. */
    private static final class NoteRenderer extends DefaultTreeCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected,
                                                      boolean expanded, boolean leaf, int row, boolean focus) {
            super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, focus);
            Object item = ((DefaultMutableTreeNode) value).getUserObject();
            setIcon(null);
            setBorder(javax.swing.BorderFactory.createEmptyBorder(Theme.px(4), Theme.px(4), Theme.px(4), Theme.px(4)));
            setBackgroundSelectionColor(Theme.MINT);
            setBorderSelectionColor(null);
            setTextSelectionColor(Theme.INK);
            if (item instanceof Lecture lecture) {
                setFont(Theme.BOLD);
                setText(lecture.getDisplayTitle() + "   (" + lecture.getParts().size() + " parts)");
            } else if (item instanceof LearningResource note) {
                setFont(Theme.BODY);
                setText(note.getTitle() + "   · " + note.getResourceType());
            } else {
                setFont(Theme.BOLD);
                setForeground(Theme.MUTED);
            }
            return this;
        }
    }

    private void search() {
        String query = search.getText().trim();
        if (query.isEmpty()) {
            showCourse();
            return;
        }
        root.removeAllChildren();
        DefaultMutableTreeNode found = new DefaultMutableTreeNode("Search results for \"" + query + "\"");
        student().getCourses().stream().flatMap(c -> c.getResources().stream())
                .filter(r -> r.matches(query)).forEach(r -> found.add(new DefaultMutableTreeNode(r)));
        root.add(found);
        treeModel.reload();
        tree.expandRow(0);
        Widgets.setText(content, found.getChildCount() == 0 ? "No matching notes in any course."
                : found.getChildCount() + " matching notes in all courses. Select one to read it.");
    }

    // ---------- courses ----------

    private Course selectedCourse() {
        Course course = course();
        if (course == null) Widgets.error(this, "Select a course first.");
        return course;
    }

    private void addCourse() {
        JTextField code = new JTextField(20);
        JTextField name = new JTextField(20);
        JTextField description = new JTextField(20);
        if (!Widgets.form(this, "Add course", "Code", code, "Name", name, "Description", description)) return;
        change(() -> {
            Course course = new Course(student().nextCourseId(), code.getText(), name.getText(), description.getText());
            if (!student().enrollInCourse(course))
                throw new IllegalArgumentException("A course with this code already exists.");
            courseList.setSelectedValue(course, true);
        });
    }

    private void fromProgramme() {
        List<Course> added = ProgrammeDialog.show(this, context(), student());
        shell.changed();
        refresh();
        if (!added.isEmpty()) {
            courseList.setSelectedValue(added.get(0), true);
            Widgets.info(this, added.size() + " course(s) added. Import your lecture PDFs into each course.");
        }
    }

    private void editCourse() {
        Course course = selectedCourse();
        if (course == null) return;
        JTextField code = new JTextField(course.getCode(), 20);
        JTextField name = new JTextField(course.getName(), 20);
        JTextField description = new JTextField(course.getDescription(), 28);
        if (Widgets.form(this, "Edit course", "Code", code, "Name", name, "Description", description))
            change(() -> student().editCourse(course, code.getText(), name.getText(), description.getText()));
    }

    private void deleteCourse() {
        Course course = selectedCourse();
        if (course != null && Widgets.confirm(this, "Delete " + course
                + "?\nIts lectures, notes, quizzes, goals, study sessions and results are deleted too."))
            change(() -> student().removeCourse(course));
    }

    private void importCourses() {
        File examples = new File("examples");
        JFileChooser chooser = new JFileChooser(examples.isDirectory() ? examples : null);
        chooser.setDialogTitle("Choose a course file");
        chooser.setFileFilter(new FileNameExtensionFilter("Course text files (*.txt)", "txt"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            var imported = context().importer().importFile(student(), chooser.getSelectedFile().toPath());
            shell.changed();
            refresh();
            courseList.setSelectedValue(imported.get(0), true);
            Widgets.info(this, "Imported " + imported.size() + " course(s).");
        } catch (IOException ex) {
            Widgets.error(this, "The file could not be read.");
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, "Nothing was imported.\n" + ex.getMessage());
        }
    }

    private void exportCourse() {
        Course course = selectedCourse();
        if (course == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(course.getCode().replaceAll("[^A-Za-z0-9-]", "-") + ".txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            context().exporter().export(course, chooser.getSelectedFile().toPath());
            Widgets.info(this, "Saved. A classmate can import this file.");
        } catch (IOException ex) {
            Widgets.error(this, "The file could not be written.");
        }
    }

    // ---------- lectures ----------

    private void importLecture() {
        Course course = selectedCourse();
        if (course == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a lecture (PDF or text) for " + course.getCode());
        chooser.setFileFilter(new FileNameExtensionFilter("Lectures (*.pdf, *.txt, *.md)", "pdf", "txt", "md"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path file = chooser.getSelectedFile().toPath();
        busy.setText("Reading the file...");
        Widgets.inBackground(this, () -> {
            try {
                return context().lectureImporter().preview(course, file);
            } catch (IOException ex) {
                throw new IllegalArgumentException("The file could not be read: " + ex.getMessage());
            }
        }, preview -> confirmLecture(course, preview), () -> busy.setText(" "));
    }

    /** Shows the proposed number, title and parts; the student can change number and title. */
    private void confirmLecture(Course course, LectureImporter.Preview preview) {
        JSpinner number = new JSpinner(new SpinnerNumberModel(preview.number(), 1, 999, 1));
        JTextField title = new JTextField(preview.title(), 30);
        JTextArea parts = Widgets.textArea();
        StringBuilder text = new StringBuilder();
        int i = 1;
        for (var part : preview.parts())
            text.append("Part ").append(i++).append(" - ").append(part.title())
                    .append("  (").append(part.pages()).append(")\n");
        Widgets.setText(parts, text.toString());
        javax.swing.JScrollPane pane = Widgets.scroll(parts);
        pane.setPreferredSize(new java.awt.Dimension(Theme.px(460), Theme.px(180)));
        if (!Widgets.form(this, "Import lecture into " + course.getCode(), "Lecture number", number,
                "Title", title, preview.parts().size() + " parts", pane)) return;
        change(() -> {
            Lecture lecture = context().lectureImporter().importLecture(student(), course, preview,
                    (Integer) number.getValue(), title.getText());
            showCourse();
            select(lecture);
        });
    }

    // ---------- notes ----------

    private void addNote() {
        Course course = selectedCourse();
        if (course != null) noteForm(course, null);
    }

    private void edit() {
        Object value = selectedObject();
        Course course = course();
        if (value instanceof Lecture lecture && course != null) {
            JSpinner number = new JSpinner(new SpinnerNumberModel(lecture.getNumber(), 1, 999, 1));
            JTextField title = new JTextField(lecture.getTitle(), 30);
            if (Widgets.form(this, "Edit lecture", "Number", number, "Title", title))
                change(() -> course.renameLecture(lecture, (Integer) number.getValue(), title.getText()));
        } else if (value instanceof LearningResource note) {
            student().courseOf(note).ifPresent(c -> noteForm(c, note));
        } else {
            Widgets.error(this, "Select a lecture, a part or a note first.");
        }
    }

    /** One form for adding (note == null) and editing a note or a lecture part. */
    private void noteForm(Course course, LearningResource note) {
        JTextField title = new JTextField(note == null ? "" : note.getTitle(), 28);
        JComboBox<String> topic = new JComboBox<>(course.getTopics().toArray(String[]::new));
        topic.setEditable(true);
        topic.setSelectedItem(note == null ? "" : note.getTopic());
        boolean part = note != null && course.lectureOf(note).isPresent();
        topic.setEnabled(!part);
        JTextField type = new JTextField(note == null ? "Study note" : note.getResourceType());
        JComboBox<Difficulty> level = new JComboBox<>(Difficulty.values());
        level.setSelectedItem(note == null ? Difficulty.BEGINNER : note.getDifficulty());
        JTextArea text = new JTextArea(note == null ? "" : note.getContent(), 9, 40);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        if (!Widgets.form(this, (note == null ? "Add note to " : "Edit in ") + course.getCode(),
                "Title", title, "Topic", topic, "Type", type, "Difficulty", level,
                "Content", Widgets.scroll(text))) return;
        String chosenTopic = String.valueOf(topic.getEditor().getItem());
        change(() -> {
            if (note == null) {
                course.addResource(new LearningResource(student().nextResourceId(), title.getText(),
                        text.getText(), chosenTopic, type.getText(), (Difficulty) level.getSelectedItem()));
            } else {
                note.update(title.getText(), text.getText(), chosenTopic, type.getText(),
                        (Difficulty) level.getSelectedItem());
            }
        });
    }

    private void delete() {
        Object value = selectedObject();
        Course course = course();
        if (value instanceof Lecture lecture && course != null) {
            if (Widgets.confirm(this, "Delete " + lecture.getDisplayTitle() + " and its "
                    + lecture.getParts().size() + " parts?"))
                change(() -> course.removeLecture(lecture));
        } else if (value instanceof LearningResource note) {
            if (Widgets.confirm(this, "Delete \"" + note.getTitle() + "\"?"))
                change(() -> student().courseOf(note).ifPresent(c -> c.removeResource(note)));
        } else {
            Widgets.error(this, "Select a lecture, a part or a note first.");
        }
    }

    // ---------- AI on a lecture or a part ----------

    private void summarise() {
        Object value = selectedObject();
        if (!(value instanceof Lecture) && !(value instanceof LearningResource)) {
            Widgets.error(this, "Select a lecture, a part or a note first.");
            return;
        }
        aiButtons.forEach(b -> b.setEnabled(false));
        busy.setText("Summarising...");
        context().setAIStatusListener(m -> javax.swing.SwingUtilities.invokeLater(() -> busy.setText(m)));
        Widgets.inBackground(this,
                () -> value instanceof Lecture lecture ? TextReports.lectureSummary(context(), lecture)
                        : TextReports.summary(context(), (LearningResource) value),
                summary -> Widgets.setText(content, summary),
                () -> {
                    busy.setText(" ");
                    aiButtons.forEach(b -> b.setEnabled(true));
                });
    }

    private void practise() {
        Object value = selectedObject();
        Course course = course();
        List<LearningResource> sources;
        String topic;
        if (value instanceof Lecture lecture) {
            sources = lecture.getParts();
            topic = lecture.getDisplayTitle();
        } else if (value instanceof LearningResource note) {
            sources = List.of(note);
            topic = course != null && course.lectureOf(note).isPresent()
                    ? course.lectureOf(note).get().getDisplayTitle() : note.getTopic();
        } else {
            Widgets.error(this, "Select a lecture, a part or a note first.");
            return;
        }
        JComboBox<Difficulty> level = new JComboBox<>(Difficulty.values());
        level.setSelectedItem(Difficulty.INTERMEDIATE);
        JSpinner count = new JSpinner(new SpinnerNumberModel(5, 1, 10, 1));
        if (!Widgets.form(this, "Practice quiz on " + topic, "Level", level, "Questions", count)) return;
        aiButtons.forEach(b -> b.setEnabled(false));
        PracticeFlow.start(this, shell, course, topic, sources, (Difficulty) level.getSelectedItem(),
                (Integer) count.getValue(), busy::setText, () -> aiButtons.forEach(b -> b.setEnabled(true)));
    }
}
