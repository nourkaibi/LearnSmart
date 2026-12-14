package com.learnsmart.gui;

import com.learnsmart.models.Flashcard;
import com.learnsmart.models.Student;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/** Reviews the flashcards that are due today: see the question, then the answer, then say if you knew it. */
class FlashcardsDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final transient List<Flashcard> cards;
    private final JTextArea face = Widgets.textArea();
    private final JLabel counter = Widgets.label(" ", Theme.BOLD, Theme.MUTED);
    private final RoundedPanel card = new RoundedPanel(new BorderLayout(), Theme.tint(Theme.SKY, 0.5), null, 26);
    private final CardLayout buttons = new CardLayout();
    private final JPanel buttonArea = Widgets.transparent(buttons);
    private int index;
    private int known;

    private FlashcardsDialog(Component parent, Student student) {
        super(SwingUtilities.getWindowAncestor(parent), "Flashcards", ModalityType.APPLICATION_MODAL);
        cards = new ArrayList<>(student.getFlashcards().due(LocalDate.now()));
        face.setFont(Theme.font(java.awt.Font.PLAIN, 18));
        face.setOpaque(false);
        card.setBorder(Theme.padding(26));
        card.add(face);
        buttonArea.add(Widgets.row(new PillButton("Show answer", Theme.SKY, this::flip)), "front");
        buttonArea.add(Widgets.row(new PillButton("Not yet", Theme.PEACH, () -> answer(false)),
                new PillButton("I knew it", Theme.MINT, () -> answer(true))), "back");
        buttonArea.add(Widgets.row(new PillButton("Close", Theme.SKY, this::dispose)), "end");
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(Theme.padding(18));
        root.add(Widgets.header("Flashcards", "Your mistakes come back at growing intervals: 1, 3, 7, 14 and 30 days.",
                Theme.SKY), BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        JPanel bottom = Widgets.transparent(new BorderLayout());
        bottom.add(counter, BorderLayout.WEST);
        bottom.add(buttonArea, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);
        setSize(Theme.px(720), Theme.px(480));
        setLocationRelativeTo(parent);
        showFront();
    }

    /** Shows the dialog; returns how many cards were reviewed. */
    static int review(Component parent, Student student) {
        FlashcardsDialog dialog = new FlashcardsDialog(parent, student);
        dialog.setVisible(true);
        return dialog.index;
    }

    private void showFront() {
        if (index >= cards.size()) {
            card.setFill(Theme.tint(Theme.MINT, 0.4));
            Widgets.setText(face, cards.isEmpty() ? "No flashcards are due today. Well done!"
                    : "All done! You knew " + known + " of " + cards.size() + " cards.");
            counter.setText(" ");
            buttons.show(buttonArea, "end");
            return;
        }
        Flashcard c = cards.get(index);
        card.setFill(Theme.tint(Theme.SKY, 0.5));
        Widgets.setText(face, c.getFront());
        counter.setText("Card " + (index + 1) + " of " + cards.size() + "  ·  " + c.getCourse().getCode()
                + "  ·  box " + c.getBox() + " of " + Flashcard.TOP_BOX);
        buttons.show(buttonArea, "front");
    }

    private void flip() {
        card.setFill(Theme.tint(Theme.PEACH, 0.55));
        Widgets.setText(face, cards.get(index).getFront() + "\n\n" + cards.get(index).getBack());
        buttons.show(buttonArea, "back");
    }

    private void answer(boolean knew) {
        cards.get(index).review(knew, LocalDate.now());
        if (knew) known++;
        index++;
        showFront();
    }
}
