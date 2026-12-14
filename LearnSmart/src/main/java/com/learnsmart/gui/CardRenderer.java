package com.learnsmart.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

/**
 * Shows list items as small cards with a title, a grey second line and an
 * optional coloured tag. Subclasses only say what to show (template method).
 */
abstract class CardRenderer<T> implements ListCellRenderer<T> {
    private final Color accent;
    private final RoundedPanel card = new RoundedPanel(new BorderLayout(10, 2), Theme.CARD, null, 14);
    private final JLabel title = Widgets.label("", Theme.BOLD, Theme.INK);
    private final JLabel detail = Widgets.label("", Theme.SMALL, Theme.MUTED);
    private final JPanel tagHolder = Widgets.transparent(new BorderLayout());
    private final JPanel outer = narrow();

    CardRenderer(Color accent) {
        this.accent = accent;
        JPanel text = Widgets.transparent(new BorderLayout(0, 2));
        text.add(title, BorderLayout.NORTH);
        text.add(detail, BorderLayout.CENTER);
        card.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        card.add(text, BorderLayout.CENTER);
        card.add(tagHolder, BorderLayout.EAST);
        outer.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        outer.add(card);
    }

    protected abstract String title(T item);

    protected abstract String detail(T item);

    /** Text of the tag on the right, or null for none. */
    protected String tag(T item) { return null; }

    protected Color tagColor(T item) { return accent; }

    @Override
    public Component getListCellRendererComponent(JList<? extends T> list, T item, int index,
                                                  boolean selected, boolean focused) {
        title.setText(item == null ? "" : title(item));
        String second = item == null ? "" : detail(item);
        detail.setText(second);
        detail.setVisible(second != null && !second.isEmpty());
        tagHolder.removeAll();
        String tag = item == null ? null : tag(item);
        if (tag != null) tagHolder.add(Widgets.chip(tag, tagColor(item)), BorderLayout.NORTH);
        card.setFill(selected ? accent : Theme.tint(accent, 0.82));
        card.setOutline(selected ? Theme.darker(accent, 0.8) : null);
        outer.setBackground(list.getBackground());
        return outer;
    }

    /**
     * A panel that asks for little width, so the list follows the width of its
     * scroll pane instead of scrolling sideways; long texts end with "...".
     */
    static JPanel narrow() {
        return new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Dimension getPreferredSize() {
                java.awt.Dimension size = super.getPreferredSize();
                return new java.awt.Dimension(80, size.height);
            }
        };
    }
}
