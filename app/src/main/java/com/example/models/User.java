package com.example.models;

/**
 * Represents a registered CampusLostFound student or staff user.
 */
public class User {
    private final String userId;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final String studentId;
    private final String createdAt;

    public User(String userId, String name, String email, String passwordHash, String studentId, String createdAt) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.studentId = studentId;
        this.createdAt = createdAt;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
