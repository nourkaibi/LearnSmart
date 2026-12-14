package com.learnsmart.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import javax.swing.JComponent;

/** The big countdown circle: a coloured ring that fills up, with the time inside. */
class TimerRing extends JComponent {
    private static final long serialVersionUID = 1L;

    private double progress;
    private String clock = "50:00";
    private String label = "Ready";
    private Color color = Theme.SKY;

    TimerRing() {
        setPreferredSize(new Dimension(Theme.px(260), Theme.px(260)));
        setMinimumSize(new Dimension(Theme.px(140), Theme.px(140)));
    }

    void show(double progress, String clock, String label, Color color) {
        this.progress = progress;
        this.clock = clock;
        this.label = label;
        this.color = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int size = Math.min(getWidth(), getHeight()) - Theme.px(10);
        double x = (getWidth() - size) / 2.0;
        double y = (getHeight() - size) / 2.0;
        float stroke = Math.max(8, size / 13f);
        double inset = stroke / 2;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x, y, size, size));
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.tint(color, 0.6));
        g.draw(new Ellipse2D.Double(x + inset, y + inset, size - stroke, size - stroke));
        g.setColor(Theme.darker(color, 0.88));
        g.draw(new Arc2D.Double(x + inset, y + inset, size - stroke, size - stroke, 90,
                -360 * Math.max(0.001, progress), Arc2D.OPEN));
        g.setColor(Theme.INK);
        Font big = new Font(Theme.FAMILY, Font.BOLD, Math.max(18, size / 5));
        center(g, clock, big, y + size / 2.0 + big.getSize() / 3.0);
        g.setColor(Theme.MUTED);
        Font small = new Font(Theme.FAMILY, Font.BOLD, Math.max(11, size / 14));
        center(g, label.toUpperCase(), small, y + size / 2.0 + big.getSize() * 0.95);
        g.dispose();
    }

    private void center(Graphics2D g, String text, Font font, double baseline) {
        g.setFont(font);
        FontMetrics m = g.getFontMetrics();
        g.drawString(text, (float) ((getWidth() - m.stringWidth(text)) / 2.0), (float) baseline);
    }
}
