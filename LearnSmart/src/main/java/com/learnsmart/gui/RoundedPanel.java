package com.learnsmart.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** A panel with rounded corners, a fill colour and an optional outline. */
class RoundedPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final int radius;
    private Color fill;
    private Color outline;

    RoundedPanel(LayoutManager layout, Color fill, Color outline, int radius) {
        super(layout);
        this.fill = fill;
        this.outline = outline;
        this.radius = radius;
        setOpaque(false);
        setBorder(Theme.padding(14));
    }

    void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    void setOutline(Color outline) {
        this.outline = outline;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        if (outline != null) {
            g2.setColor(outline);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
