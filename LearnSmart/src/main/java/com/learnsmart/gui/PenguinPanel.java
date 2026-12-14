package com.learnsmart.gui;

import com.learnsmart.coach.CoachMessage;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Pip with a speech bubble (or a thought cloud for quiet ideas). Clicking Pip
 * shows the next reminder.
 */
class PenguinPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final Penguin penguin;
    private final JLabel text = new JLabel();
    private final Bubble bubble = new Bubble();
    private final int textWidth;

    PenguinPanel(Companion companion, int size, int textWidth, Runnable onClick) {
        super(new BorderLayout(Theme.px(4), 0));
        this.textWidth = textWidth;
        setOpaque(false);
        penguin = new Penguin(size);
        penguin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        penguin.setToolTipText("Click Pip for a tip");
        penguin.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) { onClick.run(); }
        });
        text.setFont(size < 80 ? Theme.SMALL : Theme.BODY);
        text.setForeground(Theme.INK);
        bubble.add(text);
        add(penguin, BorderLayout.WEST);
        add(bubble, BorderLayout.CENTER);
        companion.addListener(this::show);
    }

    /** Hides the bubble (Pip alone) when there is little room. */
    void setBubbleVisible(boolean visible) {
        bubble.setVisible(visible);
        revalidate();
    }

    private void show(CoachMessage message) {
        penguin.setMood(message.mood());
        bubble.thought = message.thought();
        text.setFont(text.getFont().deriveFont(message.thought() ? Font.ITALIC : Font.PLAIN));
        text.setText("<html><div style='width:" + Theme.px(textWidth) + "px'>"
                + escape(message.text()) + "</div></html>");
        revalidate();
        repaint();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** A rounded bubble with a tail towards Pip, or a cloud with little circles for thoughts. */
    private static final class Bubble extends JPanel {
        private static final long serialVersionUID = 1L;
        private boolean thought;

        Bubble() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(Theme.px(10), Theme.px(22), Theme.px(10), Theme.px(12)));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double left = Theme.px(12);
            double w = getWidth() - left - 2;
            double h = getHeight() - 2;
            Color fill = thought ? Theme.tint(Theme.SKY, 0.45) : Color.WHITE;
            Color line = thought ? Theme.darker(Theme.SKY, 0.8) : Theme.darker(Theme.PINK, 0.85);
            g.setColor(fill);
            RoundRectangle2D box = new RoundRectangle2D.Double(left, 1, w, h, Theme.px(22), Theme.px(22));
            g.fill(box);
            g.setColor(line);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(box);
            double mid = Math.min(h / 2, Theme.px(34));
            if (thought) {
                for (int i = 0; i < 2; i++) {
                    double d = Theme.px(7 - i * 3);
                    Ellipse2D dot = new Ellipse2D.Double(left - d - i * Theme.px(6), mid - d / 2 + i * 4, d, d);
                    g.setColor(fill);
                    g.fill(dot);
                    g.setColor(line);
                    g.draw(dot);
                }
            } else {
                GeneralPath tail = new GeneralPath();
                tail.moveTo(left + 1, mid - Theme.px(7));
                tail.lineTo(2, mid);
                tail.lineTo(left + 1, mid + Theme.px(7));
                g.setColor(fill);
                g.fill(tail);
                g.setColor(line);
                g.draw(new java.awt.geom.Line2D.Double(left, mid - Theme.px(7), 2, mid));
                g.draw(new java.awt.geom.Line2D.Double(2, mid, left, mid + Theme.px(7)));
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
