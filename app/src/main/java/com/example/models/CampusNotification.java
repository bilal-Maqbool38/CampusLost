package com.example.models;

/**
 * Represents an in-app and system notification record for CampusLostFound.
 */
public class CampusNotification {

    public static final String TYPE_ITEM = "ITEM";
    public static final String TYPE_RECOVERY = "RECOVERY";
    public static final String TYPE_SYNC = "SYNC";

    private String id;
    private String title;
    private String message;
    private String type;
    private String targetItemId;
    private String timestamp;
    private boolean read;

    public CampusNotification(
            String id,
            String title,
            String message,
            String type,
            String targetItemId,
            String timestamp,
            boolean read
    ) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.type = type;
        this.targetItemId = targetItemId;
        this.timestamp = timestamp;
        this.read = read;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getType() { return type; }
    public String getTargetItemId() { return targetItemId; }
    public String getTimestamp() { return timestamp; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}
