package com.example.minisocialmedia;

public class Post {
    private String text;
    private String authorId;
    private String authorName;
    private long timestamp;

    // Empty constructor required for Firestore deserialization
    public Post() {
    }

    public Post(String text, String authorId, String authorName, long timestamp) {
        this.text = text;
        this.authorId = authorId;
        this.authorName = authorName;
        this.timestamp = timestamp;
    }

    public String getText() {
        return text;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public long getTimestamp() {
        return timestamp;
    }
}