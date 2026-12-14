package com.example.models;

/**
 * Represents a student recovery/claim request submitted for a lost or found item.
 */
public class RecoveryRequest {
    private final String requestId;
    private final String itemId;
    private final String requesterId;
    private final String requesterName;
    private final String message;
    private String requestStatus;
    private final String createdAt;

    public RecoveryRequest(
            String requestId,
            String itemId,
            String requesterId,
            String requesterName,
            String message,
            String requestStatus,
            String createdAt
    ) {
        this.requestId = requestId;
        this.itemId = itemId;
        this.requesterId = requesterId;
        this.requesterName = requesterName;
        this.message = message;
        this.requestStatus = requestStatus;
        this.createdAt = createdAt;
    }

    public String getRequestId() { return requestId; }
    public String getItemId() { return itemId; }
    public String getRequesterId() { return requesterId; }
    public String getRequesterName() { return requesterName; }
    public String getMessage() { return message; }
    public String getRequestStatus() { return requestStatus; }
    public void setRequestStatus(String requestStatus) { this.requestStatus = requestStatus; }
    public String getCreatedAt() { return createdAt; }
}
