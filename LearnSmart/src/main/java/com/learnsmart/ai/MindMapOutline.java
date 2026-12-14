package com.learnsmart.ai;

import com.learnsmart.models.MindMapNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Builds mind maps from an indented outline (AI answers) or directly from notes. */
public final class MindMapOutline {
    private static final int MAX_BRANCHES = 7;
    private static final int MAX_LEAVES = 4;

    private MindMapOutline() { }

    /**
     * Reads lines such as "- Databases", "  - Keys", "    - Primary key". Two spaces
     * (or one tab) per level. Returns null if there are no branches.
     */
    public static MindMapNode parse(String outline, String title) {
        List<MindMapNode> stack = new ArrayList<>();
        List<Integer> depths = new ArrayList<>();
        MindMapNode root = new MindMapNode(shorten(title));
        stack.add(root);
        depths.add(-1);
        boolean firstLineIsRoot = false;
        int lineNumber = 0;
        for (String raw : outline.split("\\R")) {
            String expanded = raw.replace("\t", "  ");
            String text = expanded.replaceAll("^[\\s]*([-*•]|\\d+[.)])?\\s*", "").replace("**", "").trim();
            if (text.isEmpty() || text.startsWith("```")) continue;
            int depth = (expanded.length() - expanded.stripLeading().length()) / 2;
            if (lineNumber++ == 0 && depth == 0 && !expanded.stripLeading().matches("^([-*•]|\\d+[.)]).*")) {
                root.setText(shorten(text));
                firstLineIsRoot = true;
                continue;
            }
            if (firstLineIsRoot) depth = Math.max(0, depth);
            while (depths.get(depths.size() - 1) >= depth) {
                stack.remove(stack.size() - 1);
                depths.remove(depths.size() - 1);
            }
            MindMapNode parent = stack.get(stack.size() - 1);
            int limit = parent == root ? MAX_BRANCHES : MAX_LEAVES;
            if (parent.getChildren().size() >= limit || depths.size() > 3) continue;
            MindMapNode node = parent.addChild(shorten(text));
            stack.add(node);
            depths.add(depth);
        }
        return root.getChildren().isEmpty() ? null : root;
    }

    /**
     * A mind map without AI: one branch per part or paragraph of the text, and
     * the start of its first sentences as leaves.
     */
    public static MindMapNode fromText(String title, String content) {
        MindMapNode root = new MindMapNode(shorten(title));
        List<String> blocks = Arrays.stream(content.split("\\R\\s*\\R"))
                .map(String::trim).filter(b -> b.length() > 15).toList();
        if (blocks.size() <= 1) {
            for (String sentence : NoteQuestionBuilder.sentences(content)) {
                if (root.getChildren().size() == MAX_BRANCHES) break;
                root.addChild(words(sentence, 6));
            }
            return root;
        }
        for (String block : blocks) {
            if (root.getChildren().size() == MAX_BRANCHES) break;
            String[] lines = block.split("\\R", 2);
            String head = lines[0].replaceAll("(?i)^part \\d+\\s*-\\s*", "");
            MindMapNode branch = root.addChild(words(head, 6));
            String rest = lines.length > 1 ? lines[1] : "";
            for (String sentence : NoteQuestionBuilder.sentences(rest)) {
                if (branch.getChildren().size() == 3) break;
                branch.addChild(words(sentence, 6));
            }
        }
        return root;
    }

    static String words(String text, int count) {
        String[] w = text.replaceAll("[\"“”]", "").trim().split("\\s+");
        String joined = String.join(" ", Arrays.copyOf(w, Math.min(count, w.length)));
        return shorten(w.length > count ? joined + "..." : joined.replaceAll("[.:;,]$", ""));
    }

    static String shorten(String text) {
        String t = text == null || text.isBlank() ? "Main idea" : text.trim();
        return t.length() > 60 ? t.substring(0, 57) + "..." : t;
    }
}
