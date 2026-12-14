package com.learnsmart.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One idea of a mind map. A node contains child nodes, which contain their own
 * children (Composite pattern), so the whole map is handled through its root.
 */
public class MindMapNode implements Serializable {
    private static final long serialVersionUID = 2L;
    public static final int MAX_TEXT = 80;

    private String text;
    private final List<MindMapNode> children = new ArrayList<>();
    /** Where the student dragged the node, relative to its automatic place. */
    private double offsetX;
    private double offsetY;
    /** Colour chosen by the student (0-3 = the four theme colours), or -1 for automatic. */
    private int color = -1;

    public MindMapNode(String text) { setText(text); }

    public String getText() { return text; }
    public List<MindMapNode> getChildren() { return Collections.unmodifiableList(children); }
    public double getOffsetX() { return offsetX; }
    public double getOffsetY() { return offsetY; }
    public int getColor() { return color; }

    public final void setText(String newText) {
        String value = Validate.text(newText, "Text");
        if (value.length() > MAX_TEXT) throw new IllegalArgumentException("Keep an idea under " + MAX_TEXT + " characters.");
        this.text = value;
    }

    public void setColor(int color) {
        if (color < -1 || color > 3) throw new IllegalArgumentException("Unknown colour.");
        this.color = color;
    }

    public void moveBy(double dx, double dy) {
        offsetX += dx;
        offsetY += dy;
    }

    /** Puts this node and all its children back in their automatic place. */
    public void resetLayout() {
        offsetX = 0;
        offsetY = 0;
        children.forEach(MindMapNode::resetLayout);
    }

    public MindMapNode addChild(String childText) {
        MindMapNode child = new MindMapNode(childText);
        children.add(child);
        return child;
    }

    public void addChild(MindMapNode child) { children.add(Validate.required(child, "Node")); }

    /** Removes a node anywhere below this one. */
    public boolean remove(MindMapNode node) {
        if (children.remove(node)) return true;
        for (MindMapNode child : children) if (child.remove(node)) return true;
        return false;
    }

    /** The number of nodes in this branch, this one included. */
    public int size() {
        return 1 + children.stream().mapToInt(MindMapNode::size).sum();
    }

    /** The node's parent within this branch, or null. */
    public MindMapNode parentOf(MindMapNode node) {
        for (MindMapNode child : children) {
            if (child == node) return this;
            MindMapNode found = child.parentOf(node);
            if (found != null) return found;
        }
        return null;
    }

    @Override
    public String toString() { return text; }
}
