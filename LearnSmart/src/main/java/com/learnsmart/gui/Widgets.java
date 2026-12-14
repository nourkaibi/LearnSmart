package com.learnsmart.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

/** Small factory methods so that every tab looks the same. */
final class Widgets {
    private Widgets() { }

    static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** A coloured banner with the page title and a short explanation. */
    static JComponent header(String title, String subtitle, Color color) {
        RoundedPanel banner = new RoundedPanel(new BorderLayout(0, 2), color, null, 22);
        banner.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        banner.add(label(title, Theme.TITLE, Theme.INK), BorderLayout.NORTH);
        banner.add(label(subtitle, Theme.BODY, Theme.INK), BorderLayout.CENTER);
        return banner;
    }

    /** A white rounded card with a heading, optional buttons on the right and content. */
    static RoundedPanel card(String heading, JComponent content, JComponent... actions) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10), Theme.CARD, Theme.LINE, 18);
        if (heading != null || actions.length > 0) {
            JPanel top = transparent(new ResponsiveLayouts.Header());
            top.add(heading == null ? transparent(null) : label(heading, Theme.HEADING, Theme.INK));
            JPanel buttons = transparent(new ResponsiveLayouts.Wrap(FlowLayout.RIGHT, 8, 0));
            for (JComponent action : actions) buttons.add(action);
            top.add(buttons);
            card.add(top, BorderLayout.NORTH);
        }
        if (content != null) card.add(content, BorderLayout.CENTER);
        return card;
    }

    /** A small rounded label, used for tags such as the question type. */
    static JComponent chip(String text, Color color) {
        RoundedPanel chip = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0), color, null, 14);
        chip.setBorder(BorderFactory.createEmptyBorder(2, 9, 2, 9));
        chip.add(label(text, Theme.SMALL, Theme.INK));
        return chip;
    }

    static JPanel row(JComponent... items) {
        JPanel row = transparent(new ResponsiveLayouts.Wrap(FlowLayout.LEFT, 8, 0));
        for (JComponent item : items) row.add(item);
        return row;
    }

    static JPanel transparent(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    /** A scroll pane without its own border, for use inside cards. */
    static JScrollPane scroll(Component content) {
        JScrollPane pane = new JScrollPane(content);
        pane.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        pane.getViewport().setBackground(Theme.CARD);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    /** A read-only text area that wraps long lines. */
    static JTextArea textArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.BODY);
        area.setForeground(Theme.INK);
        area.setBackground(Theme.CARD);
        area.setBorder(Theme.padding(10));
        return area;
    }

    static void setText(JTextArea area, String text) {
        area.setText(text);
        area.setCaretPosition(0);
    }

    /**
     * A form of labels and fields in two columns. Returns true if the user pressed OK.
     * The arguments alternate: label text, field component.
     */
    static boolean form(Component parent, String title, Object... labelsAndFields) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i + 1 < labelsAndFields.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            panel.add(label(labelsAndFields[i].toString(), Theme.BOLD, Theme.INK), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add((Component) labelsAndFields[i + 1], c);
        }
        return JOptionPane.showConfirmDialog(parent, panel, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "LearnSmart",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "LearnSmart", JOptionPane.WARNING_MESSAGE);
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "LearnSmart", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Runs slow work (such as an AI request) off the event thread so the window
     * does not freeze, then calls done (or shows the error) on the event thread.
     */
    static <T> void inBackground(Component parent, Supplier<T> work, Consumer<T> done,
                                 Runnable always) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() { return work.get(); }

            @Override
            protected void done() {
                always.run();
                try {
                    done.accept(get());
                } catch (ExecutionException ex) {
                    error(parent, ex.getCause().getMessage());
                } catch (RuntimeException ex) {
                    error(parent, ex.getMessage());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Two columns that share the width in a fixed proportion and follow the window
     * size, instead of a fixed pixel width.
     */
    static JPanel split(JComponent left, double leftShare, JComponent right) {
        JPanel panel = transparent(new ResponsiveLayouts.Split(leftShare));
        panel.add(left);
        panel.add(right);
        return panel;
    }

    /** Wraps a component so that only the layout weights decide its width. */
    private static JComponent flexible(JComponent content) {
        JPanel holder = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Dimension getPreferredSize() {
                return new java.awt.Dimension(10, super.getPreferredSize().height);
            }

            @Override
            public java.awt.Dimension getMinimumSize() {
                return new java.awt.Dimension(10, 10);
            }
        };
        holder.setOpaque(false);
        holder.add(content);
        return holder;
    }

    /** A vertical scroll pane for a column of cards; the cards always fit its width. */
    static JScrollPane column(JComponent content) {
        JPanel tracking = new ColumnPanel(content);
        JScrollPane pane = new JScrollPane(tracking, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    /** Follows the width of the scroll pane, so nothing is cut off on the right. */
    private static final class ColumnPanel extends JPanel implements javax.swing.Scrollable {
        private static final long serialVersionUID = 1L;

        ColumnPanel(JComponent content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content, BorderLayout.NORTH);
        }

        @Override
        public java.awt.Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return r.height; }

        @Override
        public boolean getScrollableTracksViewportWidth() { return true; }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
