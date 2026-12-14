package com.learnsmart.gui;

import com.learnsmart.coach.Mood;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Pip, the study penguin, drawn with Java 2D (no image files). Its face and
 * accessories change with its mood, and it blinks and bobs gently.
 */
class Penguin extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final Color BODY = new Color(0x2F3B5C);
    private static final Color BODY_LIGHT = new Color(0x41507A);
    private static final Color BELLY = new Color(0xFFFDF8);
    private static final Color BEAK = new Color(0xFFA94D);
    private static final Color CHEEK = new Color(0xF4AAFF);

    private Mood mood = Mood.HAPPY;
    private final Timer animation;
    private long started = System.currentTimeMillis();

    Penguin(int size) {
        setPreferredSize(new Dimension(Theme.px(size), Theme.px((int) (size * 1.1))));
        setOpaque(false);
        animation = new Timer(60, e -> repaint());
    }

    void setMood(Mood mood) {
        if (mood != null && mood != this.mood) {
            this.mood = mood;
            started = System.currentTimeMillis();
            repaint();
        }
    }

    Mood getMood() { return mood; }

    @Override
    public void addNotify() {
        super.addNotify();
        animation.start();
    }

    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double w = getWidth();
        double h = getHeight();
        double s = Math.min(w, h / 1.1);          // drawing unit
        long t = System.currentTimeMillis();
        boolean lively = mood == Mood.CELEBRATING;
        double bob = Math.sin(t / (lively ? 120.0 : 450.0)) * s * (lively ? 0.035 : 0.012);
        g.translate((w - s) / 2, (h - s * 1.1) / 2 + bob);

        // Shadow and feet
        g.setColor(new Color(0, 0, 0, 25));
        g.fill(new Ellipse2D.Double(s * 0.22, s * 1.0, s * 0.56, s * 0.07));
        g.setColor(BEAK);
        g.fill(new Ellipse2D.Double(s * 0.28, s * 0.94, s * 0.18, s * 0.1));
        g.fill(new Ellipse2D.Double(s * 0.54, s * 0.94, s * 0.18, s * 0.1));

        // Flippers: hanging down, or raised (drawn after the body) when cheering
        boolean up = mood == Mood.CELEBRATING || mood == Mood.ENCOURAGING;
        double wave = lively ? Math.sin(t / 110.0) * 12 : 0;
        if (!up) {
            flipper(g, s, s * 0.14, s * 0.55, 22, BODY);
            flipper(g, s, s * 0.86, s * 0.55, -22, BODY);
        }

        // Body and belly
        g.setPaint(new java.awt.GradientPaint(0, 0, BODY_LIGHT, 0, (float) s, BODY));
        g.fill(new Ellipse2D.Double(s * 0.14, s * 0.06, s * 0.72, s * 0.92));
        g.setColor(BELLY);
        g.fill(new Ellipse2D.Double(s * 0.26, s * 0.3, s * 0.48, s * 0.64));
        g.fill(new Ellipse2D.Double(s * 0.22, s * 0.2, s * 0.25, s * 0.26));
        g.fill(new Ellipse2D.Double(s * 0.53, s * 0.2, s * 0.25, s * 0.26));

        if (up) {
            flipper(g, s, s * 0.2, s * 0.62, 140 + wave, BODY_LIGHT);
            flipper(g, s, s * 0.8, s * 0.62, -140 - wave, BODY_LIGHT);
        }

        // Scarf in mint, with a pink stripe
        g.setColor(Theme.MINT);
        g.fill(new RoundRectangle2D.Double(s * 0.2, s * 0.52, s * 0.6, s * 0.1, s * 0.08, s * 0.08));
        g.fill(new RoundRectangle2D.Double(s * 0.6, s * 0.56, s * 0.1, s * 0.22, s * 0.06, s * 0.06));
        g.setColor(Theme.PINK);
        g.fill(new java.awt.geom.Rectangle2D.Double(s * 0.6, s * 0.7, s * 0.1, s * 0.03));

        // Cheeks
        g.setColor(new Color(CHEEK.getRed(), CHEEK.getGreen(), CHEEK.getBlue(), 170));
        g.fill(new Ellipse2D.Double(s * 0.24, s * 0.38, s * 0.11, s * 0.065));
        g.fill(new Ellipse2D.Double(s * 0.65, s * 0.38, s * 0.11, s * 0.065));

        eyes(g, s, t);
        beakAndMouth(g, s);
        accessories(g, s, t);
        g.dispose();
    }

    private static void flipper(Graphics2D g, double s, double x, double y, double angle, Color color) {
        Graphics2D f = (Graphics2D) g.create();
        f.rotate(Math.toRadians(angle), x, y - s * 0.12);
        f.setColor(color);
        f.fill(new Ellipse2D.Double(x - s * 0.07, y - s * 0.14, s * 0.14, s * 0.34));
        f.dispose();
    }

    private void eyes(Graphics2D g, double s, long t) {
        double lx = s * 0.36;
        double rx = s * 0.64;
        double y = s * 0.31;
        double r = s * 0.075;
        g.setStroke(new BasicStroke((float) (s * 0.025), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.INK);
        switch (mood) {
            case CELEBRATING, ENCOURAGING, RELAXED -> {
                // Happy closed eyes: ^ ^
                g.draw(new Arc2D.Double(lx - r, y - r * 0.4, r * 2, r * 1.6, 20, 140, Arc2D.OPEN));
                g.draw(new Arc2D.Double(rx - r, y - r * 0.4, r * 2, r * 1.6, 20, 140, Arc2D.OPEN));
            }
            case SLEEPY -> {
                g.draw(new Arc2D.Double(lx - r, y - r, r * 2, r * 1.6, 200, 140, Arc2D.OPEN));
                g.draw(new Arc2D.Double(rx - r, y - r, r * 2, r * 1.6, 200, 140, Arc2D.OPEN));
            }
            default -> {
                boolean blink = (t / 100) % 38 == 0;
                if (blink) {
                    g.draw(new java.awt.geom.Line2D.Double(lx - r * 0.8, y, lx + r * 0.8, y));
                    g.draw(new java.awt.geom.Line2D.Double(rx - r * 0.8, y, rx + r * 0.8, y));
                    break;
                }
                double look = mood == Mood.THINKING ? r * 0.35 : 0;
                double lookUp = mood == Mood.THINKING ? -r * 0.35 : 0;
                for (double x : new double[]{lx, rx}) {
                    g.setColor(Theme.INK);
                    g.fill(new Ellipse2D.Double(x - r + look, y - r + lookUp, r * 2, r * 2.15));
                    g.setColor(Color.WHITE);
                    g.fill(new Ellipse2D.Double(x - r * 0.45 + look, y - r * 0.6 + lookUp, r * 0.7, r * 0.7));
                    g.fill(new Ellipse2D.Double(x + r * 0.25 + look, y + r * 0.35 + lookUp, r * 0.32, r * 0.32));
                }
                g.setColor(Theme.INK);
                if (mood == Mood.FOCUSED) {
                    // Determined eyebrows
                    g.draw(new java.awt.geom.Line2D.Double(lx - r, y - r * 1.5, lx + r * 0.9, y - r * 1.15));
                    g.draw(new java.awt.geom.Line2D.Double(rx + r, y - r * 1.5, rx - r * 0.9, y - r * 1.15));
                } else if (mood == Mood.WORRIED) {
                    g.draw(new java.awt.geom.Line2D.Double(lx - r, y - r * 1.15, lx + r * 0.9, y - r * 1.55));
                    g.draw(new java.awt.geom.Line2D.Double(rx + r, y - r * 1.15, rx - r * 0.9, y - r * 1.55));
                }
            }
        }
    }

    private void beakAndMouth(Graphics2D g, double s) {
        GeneralPath beak = new GeneralPath();
        beak.moveTo(s * 0.44, s * 0.4);
        beak.quadTo(s * 0.5, s * 0.36, s * 0.56, s * 0.4);
        beak.quadTo(s * 0.5, s * 0.5, s * 0.44, s * 0.4);
        g.setColor(BEAK);
        g.fill(beak);
        g.setColor(Theme.darker(BEAK, 0.8));
        g.setStroke(new BasicStroke((float) (s * 0.012)));
        g.draw(beak);
        g.setStroke(new BasicStroke((float) (s * 0.018), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.INK);
        if (mood == Mood.WORRIED)
            g.draw(new Arc2D.Double(s * 0.45, s * 0.475, s * 0.1, s * 0.05, 20, 140, Arc2D.OPEN));
        else if (mood == Mood.CELEBRATING) {
            g.setColor(new Color(0xE0607E));
            g.fill(new Arc2D.Double(s * 0.44, s * 0.43, s * 0.12, s * 0.09, 180, 180, Arc2D.CHORD));
        } else if (mood != Mood.THINKING && mood != Mood.SLEEPY && mood != Mood.FOCUSED)
            g.draw(new Arc2D.Double(s * 0.44, s * 0.44, s * 0.12, s * 0.06, 200, 140, Arc2D.OPEN));
    }

    private void accessories(Graphics2D g, double s, long t) {
        switch (mood) {
            case THINKING -> {
                g.setColor(Theme.darker(Theme.SKY, 0.75));
                double phase = (t / 400) % 3;
                for (int i = 0; i < 3; i++) {
                    if (i > phase) break;
                    double d = s * (0.04 + i * 0.02);
                    g.fill(new Ellipse2D.Double(s * (0.8 + i * 0.07), s * (0.12 - i * 0.07), d, d));
                }
            }
            case SLEEPY -> {
                g.setColor(Theme.darker(Theme.SKY, 0.7));
                g.fill(new Arc2D.Double(s * 0.22, s * -0.02, s * 0.56, s * 0.3, 0, 180, Arc2D.CHORD));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(s * 0.74, s * 0.0, s * 0.09, s * 0.09));
                g.setColor(Theme.MUTED);
                g.setFont(new Font(Theme.FAMILY, Font.BOLD, (int) (s * 0.13)));
                double z = (t / 600) % 2;
                g.drawString("z", (float) (s * 0.84), (float) (s * (0.18 - z * 0.03)));
                g.setFont(new Font(Theme.FAMILY, Font.BOLD, (int) (s * 0.09)));
                g.drawString("z", (float) (s * 0.93), (float) (s * 0.08));
            }
            case FOCUSED -> {
                g.setColor(Theme.PEACH);
                g.fill(new RoundRectangle2D.Double(s * 0.2, s * 0.15, s * 0.6, s * 0.07, s * 0.05, s * 0.05));
                g.fill(new Ellipse2D.Double(s * 0.77, s * 0.13, s * 0.08, s * 0.11));
            }
            case WORRIED -> {
                g.setColor(Theme.darker(Theme.SKY, 0.85));
                GeneralPath drop = new GeneralPath();
                drop.moveTo(s * 0.8, s * 0.14);
                drop.quadTo(s * 0.86, s * 0.24, s * 0.8, s * 0.26);
                drop.quadTo(s * 0.74, s * 0.24, s * 0.8, s * 0.14);
                g.fill(drop);
            }
            case CELEBRATING -> {
                Color[] colors = {Theme.MINT, Theme.SKY, Theme.PINK, Theme.PEACH};
                for (int i = 0; i < 10; i++) {
                    double x = s * (0.05 + 0.1 * i);
                    double y = s * (((t / 18 + i * 37) % 100) / 100.0) * 0.5 - s * 0.05;
                    g.setColor(colors[i % 4]);
                    g.fill(new RoundRectangle2D.Double(x, y, s * 0.04, s * 0.025, 3, 3));
                }
            }
            case RELAXED -> {
                g.setColor(Theme.MUTED);
                g.setStroke(new BasicStroke((float) (s * 0.015), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double wv = Math.sin(t / 300.0) * s * 0.01;
                GeneralPath steam = new GeneralPath();
                steam.moveTo(s * 0.86, s * 0.3);
                steam.quadTo(s * 0.9 + wv, s * 0.24, s * 0.86, s * 0.18);
                g.draw(steam);
            }
            default -> { }
        }
    }
}
