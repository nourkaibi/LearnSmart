package com.learnsmart.gui;

import com.learnsmart.models.MindMap;
import com.learnsmart.models.MindMapNode;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComponent;

/**
 * Draws a mind map as a radial tree: the main idea in the middle, branches
 * around it and their details further out, in the four theme colours. Nodes can
 * be selected, dragged (with their branch) and renamed with a double click.
 */
class MindMapCanvas extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final Color[] COLORS = {Theme.MINT, Theme.SKY, Theme.PINK, Theme.PEACH};

    private transient MindMap map;
    private transient MindMapNode selected;
    private final transient Map<MindMapNode, RoundRectangle2D> boxes = new IdentityHashMap<>();
    private final transient Map<MindMapNode, Color> colors = new IdentityHashMap<>();
    private transient Point2D dragFrom;
    private final transient Runnable onChange;
    private final transient java.util.function.Consumer<MindMapNode> onRename;

    MindMapCanvas(Runnable onChange, java.util.function.Consumer<MindMapNode> onRename) {
        this.onChange = onChange;
        this.onRename = onRename;
        setOpaque(true);
        setBackground(Color.WHITE);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                selected = nodeAt(e.getPoint());
                dragFrom = e.getPoint();
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (selected == null || dragFrom == null) return;
                double scale = view.getScaleX() == 0 ? 1 : view.getScaleX();
                selected.moveBy((e.getX() - dragFrom.getX()) / scale, (e.getY() - dragFrom.getY()) / scale);
                dragFrom = e.getPoint();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragFrom != null && selected != null) onChange.run();
                dragFrom = null;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected != null) onRename.accept(selected);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setMap(MindMap map) {
        this.map = map;
        selected = map == null ? null : map.getRoot();
        repaint();
    }

    MindMapNode getSelected() { return selected; }

    void select(MindMapNode node) {
        selected = node;
        repaint();
    }

    private MindMapNode nodeAt(java.awt.Point p) {
        Point2D inMap;
        try {
            inMap = view.inverseTransform(p, null);
        } catch (java.awt.geom.NoninvertibleTransformException ex) {
            return null;
        }
        MindMapNode hit = null;
        for (var entry : boxes.entrySet()) if (entry.getValue().contains(inMap)) hit = entry.getKey();
        return hit;
    }

    /** The whole map as a picture, for saving. */
    BufferedImage toImage() {
        BufferedImage image = new BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        MindMapNode keep = selected;
        selected = null;
        paint(g);
        selected = keep;
        g.dispose();
        return image;
    }

    private transient java.awt.geom.AffineTransform view = new java.awt.geom.AffineTransform();

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(getBackground());
        g.fillRect(0, 0, getWidth(), getHeight());
        boxes.clear();
        colors.clear();
        if (map == null) {
            g.setColor(Theme.MUTED);
            g.setFont(Theme.BODY);
            g.drawString("Choose a mind map, or make one from a lecture.", Theme.px(20), Theme.px(30));
            g.dispose();
            return;
        }
        Map<MindMapNode, Point2D> places = arrange();
        measure(map.getRoot(), places, 0);
        // Shrink the map if it is bigger than the canvas, and keep it centred.
        java.awt.geom.Rectangle2D bounds = null;
        for (RoundRectangle2D box : boxes.values())
            bounds = bounds == null ? box.getBounds2D() : bounds.createUnion(box.getBounds2D());
        double margin = Theme.px(16);
        double scale = Math.min(1.0, Math.min((getWidth() - 2 * margin) / bounds.getWidth(),
                (getHeight() - 2 * margin) / bounds.getHeight()));
        view = new java.awt.geom.AffineTransform();
        view.translate(getWidth() / 2.0, getHeight() / 2.0);
        view.scale(scale, scale);
        view.translate(-bounds.getCenterX(), -bounds.getCenterY());
        g.transform(view);
        drawLinks(g, map.getRoot(), places);
        drawNodes(g, map.getRoot(), places, 0);
        g.dispose();
    }

    /**
     * A balanced two-sided layout: the main idea in the middle, half of the
     * branches stacked on the right and half on the left, each with its details
     * in a column on the outer side, so nothing overlaps.
     */
    private Map<MindMapNode, Point2D> arrange() {
        MindMapNode root = map.getRoot();
        Map<MindMapNode, Point2D> places = new IdentityHashMap<>();
        double cx = root.getOffsetX();
        double cy = root.getOffsetY();
        places.put(root, new Point2D.Double(cx, cy));
        List<MindMapNode> branches = root.getChildren();
        int right = (branches.size() + 1) / 2;
        java.awt.FontMetrics big = getFontMetrics(Theme.font(Font.BOLD, 17));
        double rootHalf = big.stringWidth(label(root.getText(), 0)) / 2.0 + Theme.px(18);
        side(branches.subList(0, right), cx + rootHalf, cy, 1, 0, places);
        side(branches.subList(right, branches.size()), cx - rootHalf, cy, -1, right, places);
        return places;
    }

    private void side(List<MindMapNode> branches, double startX, double cy, int dir, int colorStart,
                      Map<MindMapNode, Point2D> places) {
        double row = getFontMetrics(Theme.SMALL).getHeight() + Theme.px(16);
        double gap = Theme.px(18);
        double total = 0;
        for (MindMapNode b : branches) total += blockHeight(b, row) + gap;
        double y = cy - (total - gap) / 2;
        java.awt.FontMetrics bold = getFontMetrics(Theme.BOLD);
        for (int i = 0; i < branches.size(); i++) {
            MindMapNode branch = branches.get(i);
            double block = blockHeight(branch, row);
            double half = bold.stringWidth(label(branch.getText(), 1)) / 2.0 + Theme.px(11);
            double x = startX + dir * (Theme.px(46) + half) + branch.getOffsetX();
            double by = y + block / 2 + branch.getOffsetY();
            places.put(branch, new Point2D.Double(x, by));
            int index = colorStart + i;
            colors.put(branch, branch.getColor() >= 0 ? COLORS[branch.getColor()] : COLORS[index % COLORS.length]);
            placeColumn(branch, x + dir * half, by, dir, row, places);
            y += block + gap;
        }
    }

    private static double blockHeight(MindMapNode node, double row) {
        return Math.max(row, node.getChildren().stream().mapToDouble(c -> blockHeight(c, row)).sum());
    }

    /** The details of a node in a column next to it, on the outer side. */
    private void placeColumn(MindMapNode node, double edgeX, double y, int side, double row,
                             Map<MindMapNode, Point2D> places) {
        if (node.getChildren().isEmpty()) return;
        java.awt.FontMetrics small = getFontMetrics(Theme.SMALL);
        double total = node.getChildren().stream().mapToDouble(c -> blockHeight(c, row)).sum();
        double top = y - total / 2;
        for (MindMapNode child : node.getChildren()) {
            double block = blockHeight(child, row);
            double half = small.stringWidth(label(child.getText(), 2)) / 2.0 + Theme.px(11);
            double cx = edgeX + side * (Theme.px(20) + half) + child.getOffsetX();
            double cy = top + block / 2 + child.getOffsetY();
            places.put(child, new Point2D.Double(cx, cy));
            colors.put(child, child.getColor() >= 0 ? COLORS[child.getColor()] : colors.get(node));
            placeColumn(child, cx + side * half, cy, side, row, places);
            top += block;
        }
    }

    /** Long details are shortened on the map; the full text is kept and shown when renaming. */
    private static String label(String text, int depth) {
        int max = depth == 0 ? 60 : depth == 1 ? 34 : 30;
        return text.length() > max ? text.substring(0, max - 3) + "..." : text;
    }

    /** Computes the box of every node (in map coordinates) before drawing. */
    private void measure(MindMapNode node, Map<MindMapNode, Point2D> places, int depth) {
        for (MindMapNode child : node.getChildren()) measure(child, places, depth + 1);
        java.awt.FontMetrics m = getFontMetrics(fontFor(depth));
        String text = label(node.getText(), depth);
        double w = m.stringWidth(text) + Theme.px(depth == 0 ? 36 : 22);
        double h = m.getHeight() + Theme.px(depth == 0 ? 18 : 10);
        Point2D p = places.get(node);
        boxes.put(node, new RoundRectangle2D.Double(p.getX() - w / 2, p.getY() - h / 2, w, h, h, h));
    }

    private static Font fontFor(int depth) {
        return depth == 0 ? Theme.font(Font.BOLD, 17) : depth == 1 ? Theme.BOLD : Theme.SMALL;
    }

    private void drawLinks(Graphics2D g, MindMapNode node, Map<MindMapNode, Point2D> places) {
        Point2D from = places.get(node);
        for (MindMapNode child : node.getChildren()) {
            Point2D to = places.get(child);
            g.setColor(Theme.darker(colors.get(child), 0.82));
            g.setStroke(new BasicStroke(node == map.getRoot() ? Theme.px(4) : Theme.px(2),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (node == map.getRoot()) {
                g.draw(new java.awt.geom.Line2D.Double(from, to));
            } else {
                double mx = (from.getX() + to.getX()) / 2;
                g.draw(new CubicCurve2D.Double(from.getX(), from.getY(), mx, from.getY(), mx, to.getY(),
                        to.getX(), to.getY()));
            }
            drawLinks(g, child, places);
        }
    }

    private void drawNodes(Graphics2D g, MindMapNode node, Map<MindMapNode, Point2D> places, int depth) {
        for (MindMapNode child : node.getChildren()) drawNodes(g, child, places, depth + 1);
        Point2D p = places.get(node);
        RoundRectangle2D box = boxes.get(node);
        g.setFont(fontFor(depth));
        FontMetrics m = g.getFontMetrics();
        String text = label(node.getText(), depth);
        Color base = colors.getOrDefault(node, Theme.PINK);
        g.setColor(depth == 0 ? Color.WHITE : depth == 1 ? base : Theme.tint(base, 0.55));
        g.fill(box);
        g.setColor(node == selected ? Theme.INK : depth == 0 ? Theme.darker(Theme.PINK, 0.8) : Theme.darker(base, 0.8));
        g.setStroke(new BasicStroke(node == selected ? 2.5f : depth == 0 ? 2f : 1f));
        g.draw(box);
        g.setColor(Theme.INK);
        g.drawString(text, (float) (p.getX() - m.stringWidth(text) / 2.0),
                (float) (p.getY() + m.getAscent() / 2.0 - m.getDescent() / 2.0));
    }

    /** Cycles the colour of the selected node and its branch. */
    void nextColor() {
        if (selected == null || selected == map.getRoot()) return;
        selected.setColor((selected.getColor() + 2) % (COLORS.length + 1) - 1);
        onChange.run();
        repaint();
    }
}
