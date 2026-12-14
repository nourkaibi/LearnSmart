package com.learnsmart.gui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.LayoutManager;

/** Layouts that change with the window size, so the window also works on half a screen. */
final class ResponsiveLayouts {
    private ResponsiveLayouts() { }

    /** Width under which two columns are placed one above the other. */
    static int stackBelow() { return Theme.px(720); }

    /**
     * Two components side by side in a fixed proportion, or one above the other
     * when the container is narrow.
     */
    static final class Split implements LayoutManager {
        private final double share;

        Split(double share) { this.share = share; }

        @Override
        public void layoutContainer(Container parent) {
            if (parent.getComponentCount() < 2) return;
            Insets in = parent.getInsets();
            int w = parent.getWidth() - in.left - in.right;
            int h = parent.getHeight() - in.top - in.bottom;
            int gap = Theme.px(16);
            Component a = parent.getComponent(0);
            Component b = parent.getComponent(1);
            if (w >= stackBelow()) {
                int first = (int) Math.round((w - gap) * share);
                a.setBounds(in.left, in.top, first, h);
                b.setBounds(in.left + first + gap, in.top, w - first - gap, h);
            } else {
                int first = (int) Math.round((h - gap) * Math.max(0.4, share));
                a.setBounds(in.left, in.top, w, first);
                b.setBounds(in.left, in.top + first + gap, w, h - first - gap);
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) { return new Dimension(Theme.px(400), Theme.px(400)); }

        @Override
        public Dimension minimumLayoutSize(Container parent) { return new Dimension(Theme.px(200), Theme.px(200)); }

        @Override
        public void addLayoutComponent(String name, Component comp) { }

        @Override
        public void removeLayoutComponent(Component comp) { }
    }

    /** A grid whose number of columns depends on the width (each cell at least minWidth wide). */
    static final class Grid implements LayoutManager {
        private final int minWidth;
        private final int gap;

        Grid(int minWidth, int gap) {
            this.minWidth = minWidth;
            this.gap = gap;
        }

        private int columns(Container parent) {
            int w = parent.getWidth() > 0 ? parent.getWidth() : Theme.px(1000);
            return Math.max(1, Math.min(parent.getComponentCount(), (w + gap) / (minWidth + gap)));
        }

        private int rowHeight(Container parent) {
            int h = 0;
            for (Component c : parent.getComponents()) h = Math.max(h, c.getPreferredSize().height);
            return h;
        }

        @Override
        public void layoutContainer(Container parent) {
            int n = parent.getComponentCount();
            if (n == 0) return;
            int cols = columns(parent);
            int w = (parent.getWidth() - gap * (cols - 1)) / cols;
            int h = rowHeight(parent);
            for (int i = 0; i < n; i++)
                parent.getComponent(i).setBounds((i % cols) * (w + gap), (i / cols) * (h + gap), w, h);
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            int n = parent.getComponentCount();
            int rows = n == 0 ? 0 : (n + columns(parent) - 1) / columns(parent);
            return new Dimension(minWidth, rows * rowHeight(parent) + Math.max(0, rows - 1) * gap);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) { return preferredLayoutSize(parent); }

        @Override
        public void addLayoutComponent(String name, Component comp) { }

        @Override
        public void removeLayoutComponent(Component comp) { }
    }

    /**
     * A FlowLayout that wraps onto new lines and reports the height it really
     * needs, so rows of buttons never disappear off the right edge.
     */
    static final class Wrap extends FlowLayout {
        private static final long serialVersionUID = 1L;

        Wrap(int align, int hgap, int vgap) { super(align, hgap, vgap); }

        @Override
        public Dimension preferredLayoutSize(Container target) { return size(target, true); }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension d = size(target, false);
            d.width -= getHgap() + 1;
            return d;
        }

        private Dimension size(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                Container scope = target;
                while (scope.getSize().width == 0 && scope.getParent() != null) scope = scope.getParent();
                int maxWidth = scope.getSize().width;
                if (maxWidth == 0) maxWidth = Integer.MAX_VALUE;
                Insets in = target.getInsets();
                maxWidth -= in.left + in.right + getHgap() * 2;
                int width = 0;
                int height = 0;
                int rowWidth = 0;
                int rowHeight = 0;
                for (Component c : target.getComponents()) {
                    if (!c.isVisible()) continue;
                    Dimension d = preferred ? c.getPreferredSize() : c.getMinimumSize();
                    if (rowWidth + d.width > maxWidth && rowWidth > 0) {
                        width = Math.max(width, rowWidth);
                        height += rowHeight + getVgap();
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    if (rowWidth > 0) rowWidth += getHgap();
                    rowWidth += d.width;
                    rowHeight = Math.max(rowHeight, d.height);
                }
                width = Math.max(width, rowWidth);
                height += rowHeight;
                return new Dimension(width + in.left + in.right + getHgap() * 2,
                        height + in.top + in.bottom + getVgap() * 2);
            }
        }
    }

    /**
     * A card heading on the left with its buttons on the right; when there is
     * not enough room, the buttons move under the heading and wrap.
     */
    static final class Header implements LayoutManager {
        @Override
        public void layoutContainer(Container parent) {
            Component heading = parent.getComponent(0);
            Component actions = parent.getComponent(1);
            int w = parent.getWidth();
            Dimension hd = heading.getPreferredSize();
            Dimension ad = actions.getPreferredSize();
            if (hd.width + ad.width + Theme.px(12) <= w) {
                int h = Math.max(hd.height, ad.height);
                heading.setBounds(0, (h - hd.height) / 2, hd.width, hd.height);
                actions.setBounds(w - ad.width, (h - ad.height) / 2, ad.width, ad.height);
            } else {
                heading.setBounds(0, 0, Math.min(w, hd.width), hd.height);
                int ah = actions.getMinimumSize().height;
                actions.setBounds(0, hd.height + Theme.px(4), w, Math.max(ah, actions.getPreferredSize().height));
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Component heading = parent.getComponent(0);
            Component actions = parent.getComponent(1);
            Dimension hd = heading.getPreferredSize();
            Dimension ad = actions.getPreferredSize();
            int w = parent.getWidth();
            if (w == 0 || hd.width + ad.width + Theme.px(12) <= w)
                return new Dimension(hd.width + ad.width + Theme.px(12), Math.max(hd.height, ad.height));
            actions.setSize(w, 1);
            return new Dimension(w, hd.height + Theme.px(4) + actions.getPreferredSize().height);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) { return new Dimension(Theme.px(100), 10); }

        @Override
        public void addLayoutComponent(String name, Component comp) { }

        @Override
        public void removeLayoutComponent(Component comp) { }
    }
}
