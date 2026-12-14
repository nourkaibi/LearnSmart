package com.learnsmart.models;

import java.io.Serializable;
import java.time.LocalDate;

/** A mind map of a course, made by the AI or by the student. */
public class MindMap implements Serializable {
    private static final long serialVersionUID = 2L;

    private final MindMapNode root;
    private final boolean generated;
    private final LocalDate created;

    public MindMap(MindMapNode root, boolean generated) {
        this.root = Validate.required(root, "Main idea");
        this.generated = generated;
        this.created = LocalDate.now();
    }

    public MindMapNode getRoot() { return root; }
    public String getTitle() { return root.getText(); }
    public boolean isGenerated() { return generated; }
    public LocalDate getCreated() { return created; }

    @Override
    public String toString() { return getTitle() + (generated ? " (AI)" : " (mine)"); }
}
