package com.example.unishare.models;

import com.google.gson.annotations.SerializedName;

public class Comment {
    private String id;
    @SerializedName("post_id")
    private String postId;
    @SerializedName("user_id")
    private String userId;
    private String content;
    @SerializedName("created_at")
    private String createdAt;
    @SerializedName("profiles")
    private Profile profile;

    public Comment(String postId, String userId, String content) {
        this.postId = postId;
        this.userId = userId;
        this.content = content;
    }

    public String getId() { return id; }
    public String getPostId() { return postId; }
    public String getUserId() { return userId; }
    public String getContent() { return content; }
    public String getCreatedAt() { return createdAt; }
    public Profile getProfile() { return profile; }
}
