package com.example.unishare.models;

import com.google.gson.annotations.SerializedName;

public class Profile {
    private String id; // This matches the user UUID from auth.users
    @SerializedName("full_name")
    private String fullName;
    private String username;
    private String university;
    private String department;

    public Profile(String id, String fullName, String username, String university, String department) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.university = university;
        this.department = department;
    }

    // Getters
    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    public String getUniversity() { return university; }
    public String getDepartment() { return department; }
}
