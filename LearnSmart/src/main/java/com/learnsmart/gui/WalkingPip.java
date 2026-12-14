package com.learnsmart.gui;

import com.learnsmart.coach.Mood;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Pip waddling across the bottom of the window now and then. It is drawn on the
 * window's glass pane, which has no mouse listeners, so clicks still reach the
 * buttons underneath.
 */
class WalkingPip extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int STEP_MS = 30;

    private final Penguin penguin = new Penguin(70);
    private final Timer timer = new Timer(STEP_MS, e -> step());
    private double x;
    private double speed;
    private long started;
    private String line = "";
    private Runnable whenDone = () -> { };

    WalkingPip() {
        setOpaque(false);
        setVisible(false);
    }

    boolean isWalking() { return timer.isRunning(); }

    /** Walks across once, saying a short line on the way. */
    void walk(String says, Mood mood, boolean leftToRight, Runnable done) {
        if (timer.isRunning() || getWidth() == 0) return;
        int size = pipSize();
        line = says == null ? "" : says;
        penguin.setMood(mood);
        penguin.setSize(size, (int) (size * 1.1));
        speed = (leftToRight ? 1 : -1) * Math.max(2.0, getWidth() / 260.0);
        x = leftToRight ? -size : getWidth();
        started = System.currentTimeMillis();
        whenDone = done == null ? () -> { } : done;
        setVisible(true);
        timer.start();
    }

    private int pipSize() { return Theme.px(70); }

    private void step() {
        x += speed;
        if (x > getWidth() + pipSize() || x < -pipSize() * 2) {
            timer.stop();
            setVisible(false);
            whenDone.run();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!timer.isRunning()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int size = pipSize();
        long t = System.currentTimeMillis() - started;
        double waddle = Math.sin(t / 110.0);
        double hop = Math.abs(Math.sin(t / 110.0)) * Theme.px(4);
        double y = getHeight() - size * 1.1 - Theme.px(14) - hop;

        // A little speech bubble above Pip for the first seconds of the walk.
        if (!line.isEmpty() && t < 5500) {
            g.setFont(Theme.BOLD);
            FontMetrics m = g.getFontMetrics();
            int w = m.stringWidth(line) + Theme.px(22);
            int h = m.getHeight() + Theme.px(12);
            double bx = Math.max(4, Math.min(getWidth() - w - 4, x + size / 2.0 - w / 2.0));
            double by = y - h - Theme.px(6);
            RoundRectangle2D box = new RoundRectangle2D.Double(bx, by, w, h, h, h);
            g.setColor(Color.WHITE);
            g.fill(box);
            g.setColor(Theme.darker(Theme.PINK, 0.85));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(box);
            g.setColor(Theme.INK);
            g.drawString(line, (float) (bx + Theme.px(11)), (float) (by + Theme.px(6) + m.getAscent()));
        }

        // Pip, facing the walking direction and rocking from foot to foot.
        Graphics2D p = (Graphics2D) g.create();
        p.translate(x + size / 2.0, y + size * 0.55);
        p.rotate(Math.toRadians(waddle * 7));
        if (speed < 0) p.scale(-1, 1);
        p.translate(-size / 2.0, -size * 0.55);
        penguin.paint(p);
        p.dispose();
        g.dispose();
    }
}
