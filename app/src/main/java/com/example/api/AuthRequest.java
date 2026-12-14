package com.example.api;

import com.google.gson.annotations.SerializedName;

/**
 * JSON request payload for login and registration REST endpoints.
 */
public class AuthRequest {

    @SerializedName("name")
    private String name;

    @SerializedName("email")
    private String email;

    @SerializedName("password")
    private String password;

    @SerializedName("studentId")
    private String studentId;

    public AuthRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public AuthRequest(String name, String email, String password, String studentId) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.studentId = studentId;
    }
}
