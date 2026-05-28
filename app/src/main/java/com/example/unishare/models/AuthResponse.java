package com.example.unishare.models;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("access_token")
    private String accessToken;
    
    private User user;

    public String getAccessToken() {
        return accessToken;
    }

    public User getUser() {
        return user;
    }

    public static class User {
        private String id;
        private String email;
        private java.util.List<Object> identities;

        @SerializedName("user_metadata")
        private java.util.Map<String, Object> userMetadata;

        public String getId() {
            return id;
        }

        public String getEmail() {
            return email;
        }

        public java.util.List<Object> getIdentities() {
            return identities;
        }

        public java.util.Map<String, Object> getUserMetadata() {
            return userMetadata;
        }
    }
}
