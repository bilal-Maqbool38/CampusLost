package com.example.models;

import java.io.Serializable;

/**
 * Represents a Lost or Found campus item report.
 */
public class CampusItem implements Serializable {

    public static final String TYPE_LOST = "LOST";
    public static final String TYPE_FOUND = "FOUND";

    public static final String STATUS_OPEN = "OPEN";
    public static final String STATUS_RECOVERED = "RECOVERED";

    private String itemId;
    private String title;
    private String description;
    private String category;
    private String itemType;
    private String location;
    private String imagePath;
    private String date;
    private String status;
    private String userId;
    private String reporterName;
    private String reporterEmail;
    private double latitude;
    private double longitude;
    private boolean synced;

    public CampusItem(
            String itemId,
            String title,
            String description,
            String category,
            String itemType,
            String location,
            String imagePath,
            String date,
            String status,
            String userId,
            String reporterName,
            String reporterEmail
    ) {
        this.itemId = itemId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.itemType = itemType;
        this.location = location;
        this.imagePath = imagePath;
        this.date = date;
        this.status = status;
        this.userId = userId;
        this.reporterName = reporterName;
        this.reporterEmail = reporterEmail;
        this.latitude = 37.4275;
        this.longitude = -122.1697;
        this.synced = true;
    }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }

    public String getReporterEmail() { return reporterEmail; }
    public void setReporterEmail(String reporterEmail) { this.reporterEmail = reporterEmail; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public boolean isSynced() { return synced; }
    public void setSynced(boolean synced) { this.synced = synced; }

    public boolean isLost() {
        return TYPE_LOST.equalsIgnoreCase(itemType);
    }

    public boolean isRecovered() {
        return STATUS_RECOVERED.equalsIgnoreCase(status);
    }
}
