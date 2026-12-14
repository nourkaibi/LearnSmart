package com.learnsmart.gui;

import com.learnsmart.models.Course;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionDraft;
import com.learnsmart.questions.QuestionType;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

/**
 * Dialog to create or edit a question of any type. It works on a QuestionDraft,
 * and QuestionDraft.build() creates the right Question subclass.
 */
class QuestionEditor extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final int MAX_OPTIONS = 6;

    private final JComboBox<QuestionType> type = new JComboBox<>(QuestionType.values());
    private final JComboBox<String> topic;
    private final JTextArea text = area(3);
    private final JTextArea explanation = area(2);
    private final JSpinner points = new JSpinner(new SpinnerNumberModel(2, 1, 20, 1));
    private final CardLayout answerCards = new CardLayout();
    private final JPanel answerPanel = Widgets.transparent(answerCards);
    private final List<JTextField> options = new ArrayList<>();
    private final ButtonGroup correctOption = new ButtonGroup();
    private final List<JRadioButton> optionButtons = new ArrayList<>();
    private final JRadioButton isTrue = radio("True");
    private final JRadioButton isFalse = radio("False");
    private final JTextField number = new JTextField(12);
    private transient Question result;

    private QuestionEditor(Component parent, Course course, Question existing) {
        super(SwingUtilities.getWindowAncestor(parent),
                existing == null ? "New question" : "Edit question", ModalityType.APPLICATION_MODAL);
        topic = new JComboBox<>(course.getTopics().toArray(String[]::new));
        topic.setEditable(true);
        topic.setSelectedItem("");

        answerPanel.add(choicePanel(), QuestionType.MULTIPLE_CHOICE.name());
        ButtonGroup tf = new ButtonGroup();
        tf.add(isTrue);
        tf.add(isFalse);
        isTrue.setSelected(true);
        answerPanel.add(Widgets.row(isTrue, isFalse), QuestionType.TRUE_FALSE.name());
        answerPanel.add(Widgets.row(number, Widgets.label("accepted within ±"
                + QuestionDraft.NUMERIC_TOLERANCE, Theme.SMALL, Theme.MUTED)), QuestionType.NUMERIC.name());
        type.addActionListener(e -> typeChanged(true));

        JPanel form = Widgets.transparent(new GridBagLayout());
        int row = 0;
        row = add(form, row, "Type", type);
        row = add(form, row, "Topic", topic);
        row = add(form, row, "Question", Widgets.scroll(text));
        row = add(form, row, "Correct answer", answerPanel);
        row = add(form, row, "Explanation", Widgets.scroll(explanation));
        add(form, row, "Points", points);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(Theme.padding(18));
        root.add(Widgets.header(existing == null ? "New question" : "Edit question",
                "Give the question the same topic as a note so recommendations can find it.",
                Theme.SKY), BorderLayout.NORTH);
        root.add(Widgets.card(null, form), BorderLayout.CENTER);
        JPanel buttons = Widgets.transparent(new BorderLayout());
        buttons.add(Widgets.row(new PillButton("Cancel", Theme.LINE, true, this::dispose),
                new PillButton("Save question", Theme.MINT, this::save)), BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        if (existing != null) fill(existing.toDraft());
        else typeChanged(true);
        pack();
        setLocationRelativeTo(parent);
    }

    /** Shows the dialog. Returns the new or edited question, or null if cancelled. */
    static Question show(Component parent, Course course, Question existing) {
        QuestionEditor editor = new QuestionEditor(parent, course, existing);
        editor.setVisible(true);
        return editor.result;
    }

    private JPanel choicePanel() {
        JPanel panel = Widgets.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 0, 2, 6);
        for (int i = 0; i < MAX_OPTIONS; i++) {
            JRadioButton correct = radio(String.valueOf((char) ('A' + i)));
            correctOption.add(correct);
            optionButtons.add(correct);
            JTextField option = new JTextField(30);
            options.add(option);
            c.gridy = i;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            panel.add(correct, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add(option, c);
        }
        optionButtons.get(0).setSelected(true);
        c.gridy = MAX_OPTIONS;
        c.gridx = 1;
        panel.add(Widgets.label("Tick the correct option. Leave unused options empty.",
                Theme.SMALL, Theme.MUTED), c);
        return panel;
    }

    private void typeChanged(boolean resetPoints) {
        QuestionType chosen = (QuestionType) type.getSelectedItem();
        answerCards.show(answerPanel, chosen.name());
        if (resetPoints) points.setValue(chosen.defaultPoints());
        pack();
    }

    private void fill(QuestionDraft d) {
        type.setSelectedItem(d.type());
        type.setEnabled(false);
        typeChanged(false);
        topic.setSelectedItem(d.topic());
        text.setText(d.text());
        explanation.setText(d.explanation());
        points.setValue(d.points());
        switch (d.type()) {
            case MULTIPLE_CHOICE -> {
                for (int i = 0; i < d.options().size() && i < MAX_OPTIONS; i++)
                    options.get(i).setText(d.options().get(i));
                int correct = Character.toUpperCase(d.answer().charAt(0)) - 'A';
                if (correct >= 0 && correct < MAX_OPTIONS) optionButtons.get(correct).setSelected(true);
            }
            case TRUE_FALSE -> (Boolean.parseBoolean(d.answer()) ? isTrue : isFalse).setSelected(true);
            case NUMERIC -> number.setText(d.answer());
        }
    }

    private void save() {
        QuestionType chosen = (QuestionType) type.getSelectedItem();
        List<String> filled = new ArrayList<>();
        String answer;
        switch (chosen) {
            case MULTIPLE_CHOICE -> {
                // Skip empty rows but keep the ticked option's new letter.
                answer = "";
                for (int i = 0; i < MAX_OPTIONS; i++) {
                    String value = options.get(i).getText().trim();
                    if (optionButtons.get(i).isSelected()) {
                        if (value.isEmpty()) {
                            Widgets.error(this, "The ticked option is empty.");
                            return;
                        }
                        answer = String.valueOf((char) ('A' + filled.size()));
                    }
                    if (!value.isEmpty()) filled.add(value);
                }
            }
            case TRUE_FALSE -> answer = String.valueOf(isTrue.isSelected());
            default -> answer = number.getText().trim().replace(',', '.');
        }
        try {
            result = new QuestionDraft(chosen, String.valueOf(topic.getEditor().getItem()),
                    text.getText(), filled, answer, explanation.getText(),
                    (Integer) points.getValue()).build();
            dispose();
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, ex.getMessage());
        }
    }

    private static int add(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 8);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(Widgets.label(label, Theme.BOLD, Theme.INK), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
        return row + 1;
    }

    private static JTextArea area(int rows) {
        JTextArea area = new JTextArea(rows, 34);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.BODY);
        return area;
    }

    private static JRadioButton radio(String text) {
        JRadioButton button = new JRadioButton(text);
        button.setOpaque(false);
        button.setFont(Theme.BOLD);
        return button;
    }
}
