package com.learnsmart.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** A rounded progress bar in a theme colour. */
class ProgressBar extends JComponent {
    private static final long serialVersionUID = 1L;

    private final Color color;
    private double percent;

    ProgressBar(Color color, double percent) {
        this.color = color;
        setValue(percent);
        setPreferredSize(new Dimension(Theme.px(200), Theme.px(12)));
        setMinimumSize(new Dimension(40, 12));
    }

    void setValue(double percent) {
        this.percent = Math.max(0, Math.min(100, percent));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int h = getHeight();
        g2.setColor(Theme.tint(color, 0.6));
        g2.fillRoundRect(0, 0, getWidth(), h, h, h);
        int filled = (int) Math.round(getWidth() * percent / 100.0);
        if (filled > 0) {
            g2.setColor(Theme.darker(color, 0.9));
            g2.fillRoundRect(0, 0, Math.max(filled, h), h, h, h);
        }
        g2.dispose();
    }
}
