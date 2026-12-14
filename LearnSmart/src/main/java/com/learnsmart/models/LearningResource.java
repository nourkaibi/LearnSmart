package com.learnsmart.models;

import java.io.Serializable;
import java.util.Locale;

/** A study note, video, article, etc. attached to a course. */
public class LearningResource implements Serializable {
    private static final long serialVersionUID = 2L;

    private final int resourceId;
    private String title;
    private String content;
    private String topic;
    private String resourceType;
    private Difficulty difficulty;

    public LearningResource(int resourceId, String title, String content,
                            String topic, String resourceType, Difficulty difficulty) {
        this.resourceId = Validate.positive(resourceId, "Resource ID");
        update(title, content, topic, resourceType, difficulty);
    }

    public int getResourceId() { return resourceId; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getTopic() { return topic; }
    public String getResourceType() { return resourceType; }
    public Difficulty getDifficulty() { return difficulty; }

    /** Replaces every editable field. Nothing changes if one value is invalid. */
    public final void update(String title, String content, String topic,
                             String resourceType, Difficulty difficulty) {
        String newTitle = Validate.text(title, "Title");
        String newContent = Validate.text(content, "Content");
        String newTopic = Validate.text(topic, "Topic");
        String newType = Validate.text(resourceType, "Resource type");
        Difficulty newDifficulty = Validate.required(difficulty, "Difficulty");
        this.title = newTitle;
        this.content = newContent;
        this.topic = newTopic;
        this.resourceType = newType;
        this.difficulty = newDifficulty;
    }

    /** Case-insensitive search over title, topic and content. */
    public boolean matches(String query) {
        if (query == null || query.isBlank()) return false;
        String q = query.trim().toLowerCase(Locale.ROOT);
        return (title + " " + topic + " " + content).toLowerCase(Locale.ROOT).contains(q);
    }

    @Override
    public String toString() {
        return String.format("%s (%s, %s) - topic: %s",
                title, resourceType, difficulty.label(), topic);
    }
}
