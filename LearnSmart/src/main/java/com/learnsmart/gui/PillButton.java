package com.learnsmart.gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

/** A rounded button filled with one of the theme colours. Looks the same on every system. */
class PillButton extends JButton {
    private static final long serialVersionUID = 1L;

    private Color fill;
    private final boolean outlined;
    private boolean selected;

    /** A filled button. */
    PillButton(String text, Color fill, Runnable action) { this(text, fill, false, action); }

    PillButton(String text, Color fill, boolean outlined, Runnable action) {
        super(text);
        this.fill = fill;
        this.outlined = outlined;
        setFont(Theme.BOLD);
        setForeground(Theme.INK);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 16, 8, 16));
        if (action != null) addActionListener(e -> action.run());
    }

    void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    /** Used by the sidebar to mark the current page. */
    void setChosen(boolean chosen) {
        this.selected = chosen;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, Theme.px(36)));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean hover = getModel().isRollover() && isEnabled();
        boolean pressed = getModel().isPressed();
        Color background;
        if (!isEnabled()) background = Theme.tint(Theme.LINE, 0.3);
        else if (outlined && !selected) background = hover ? Theme.tint(fill, 0.55) : Theme.CARD;
        else background = pressed ? Theme.darker(fill, 0.88) : hover ? Theme.darker(fill, 0.95) : fill;
        int arc = getHeight();
        g2.setColor(background);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (outlined || !isEnabled()) {
            g2.setColor(isEnabled() ? Theme.darker(fill, 0.85) : Theme.LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }
        g2.dispose();
        setForeground(isEnabled() ? Theme.INK : Theme.MUTED);
        super.paintComponent(g);
    }
}
