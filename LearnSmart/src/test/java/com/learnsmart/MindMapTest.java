package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.MindMapOutline;
import com.learnsmart.ai.SimulatedAIService;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Course;
import com.learnsmart.models.MindMap;
import com.learnsmart.models.MindMapNode;
import org.junit.jupiter.api.Test;

class MindMapTest {

    @Test
    void outlineFromTheAiBecomesATree() {
        String reply = String.join("\n",
                "Relational Databases",
                "- Keys",
                "  - Primary key",
                "  - Foreign key",
                "- Normalization",
                "  - 1NF",
                "  - 2NF",
                "    - No partial dependency",
                "- SQL");
        MindMapNode root = MindMapOutline.parse(reply, "Lecture 2");
        assertEquals("Relational Databases", root.getText());
        assertEquals(3, root.getChildren().size());
        assertEquals("Primary key", root.getChildren().get(0).getChildren().get(0).getText());
        assertEquals("No partial dependency",
                root.getChildren().get(1).getChildren().get(1).getChildren().get(0).getText());
        assertEquals(9, root.size());
    }

    @Test
    void outlineWithoutRootLineUsesTheTitleAndUnreadableAnswersGiveNull() {
        MindMapNode root = MindMapOutline.parse("- One\n- Two\n  * Detail", "Lecture 4");
        assertEquals("Lecture 4", root.getText());
        assertEquals(2, root.getChildren().size());
        assertNull(MindMapOutline.parse("Sorry, I cannot help with that.", "x"));
    }

    @Test
    void simulatedMindMapComesFromTheNotes() {
        Course db = SampleData.createSampleStudent().findCourse(4).orElseThrow();
        String text = String.join("\n\n", db.getResources().stream()
                .map(r -> r.getTitle() + "\n" + r.getContent()).toList());
        MindMapNode root = new SimulatedAIService().generateMindMap(db.getName(), text);
        assertEquals(4, root.getChildren().size());
        assertEquals("Keys and relationships", root.getChildren().get(0).getText());
        assertFalse(root.getChildren().get(0).getChildren().isEmpty());
    }

    @Test
    void nodesCanBeEditedMovedAndRemoved() {
        MindMapNode root = new MindMapNode("OOP");
        MindMapNode inheritance = root.addChild("Inheritance");
        MindMapNode detail = inheritance.addChild("extends");
        detail.moveBy(10, -5);
        assertEquals(10, detail.getOffsetX(), 0.001);
        root.resetLayout();
        assertEquals(0, detail.getOffsetX(), 0.001);
        assertSame(inheritance, root.parentOf(detail));
        assertTrue(root.remove(detail));
        assertEquals(2, root.size());
        assertThrows(IllegalArgumentException.class, () -> root.addChild(" "));
        assertThrows(IllegalArgumentException.class, () -> inheritance.setColor(7));
        Course course = new Course(1, "X", "X", "x");
        course.addMindMap(new MindMap(root, false));
        assertEquals("OOP (mine)", course.getMindMaps().get(0).toString());
    }
}
