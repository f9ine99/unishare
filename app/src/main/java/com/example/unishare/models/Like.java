package com.example.unishare.models;

import com.google.gson.annotations.SerializedName;

public class Like {
    @SerializedName("user_id")
    private String userId;
    @SerializedName("post_id")
    private String postId;

    public Like(String userId, String postId) {
        this.userId = userId;
        this.postId = postId;
    }
}
