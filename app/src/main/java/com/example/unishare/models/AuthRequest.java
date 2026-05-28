package com.example.unishare.models;

public class AuthRequest {
    private String email;
    private String password;
    private java.util.Map<String, Object> data;

    public AuthRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public AuthRequest(String email, String password, java.util.Map<String, Object> data) {
        this.email = email;
        this.password = password;
        this.data = data;
    }
}
