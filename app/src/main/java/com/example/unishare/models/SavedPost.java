package com.example.unishare.models;

import com.google.gson.annotations.SerializedName;

public class SavedPost {
    @SerializedName("user_id")
    private final String userId;
    @SerializedName("post_id")
    private final String postId;

    public SavedPost(String userId, String postId) {
        this.userId = userId;
        this.postId = postId;
    }
}
