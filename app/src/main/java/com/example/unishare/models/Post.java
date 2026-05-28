package com.example.unishare.models;

import com.example.unishare.utils.PostCategory;
import com.google.gson.annotations.SerializedName;
import java.util.List;

public class Post {
    private String id;
    @SerializedName("user_id")
    private String userId;

    private String category;
    private String title;
    private String content;
    private String university;
    private String department;
    private String course;

    @SerializedName("resource_path")
    private String resourcePath;
    @SerializedName("resource_name")
    private String resourceName;
    @SerializedName("resource_mime")
    private String resourceMime;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("profiles")
    private Profile authorProfile;

    @SerializedName("likes")
    private List<LikeUser> rawLikes;

    @SerializedName("saved_posts")
    private List<SaveUser> rawSaves;
    @SerializedName("comments")
    private List<CommentRef> rawComments;

    private static class LikeUser {
        @SerializedName("user_id")
        String userId;
    }

    private static class SaveUser {
        @SerializedName("user_id")
        String userId;
    }
    private static class CommentRef {
        @SerializedName("user_id")
        String userId;
    }

    private boolean isLiked = false;
    private boolean isSaved = false;
    private int likesCount = 0;
    private int commentsCount = 0;

    public Post(String userId, String category, String title, String content,
                  String university, String department, String course) {
        this.userId = userId;
        this.category = PostCategory.normalize(category);
        this.title = title;
        this.content = content;
        this.university = university;
        this.department = department;
        this.course = course;
    }

    public void setResource(String path, String name, String mime) {
        this.resourcePath = path;
        this.resourceName = name;
        this.resourceMime = mime;
    }

    public void calculateLikeState(String currentUserId) {
        if (rawLikes != null) {
            this.likesCount = rawLikes.size();
            this.isLiked = false;
            for (LikeUser lu : rawLikes) {
                if (lu.userId != null && lu.userId.equals(currentUserId)) {
                    this.isLiked = true;
                    break;
                }
            }
        }
        isSaved = false;
        if (rawSaves != null && currentUserId != null) {
            for (SaveUser su : rawSaves) {
                if (su.userId != null && su.userId.equals(currentUserId)) {
                    isSaved = true;
                    break;
                }
            }
        }
        commentsCount = rawComments != null ? rawComments.size() : 0;
    }

    public boolean hasResource() {
        return resourcePath != null && !resourcePath.isEmpty();
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getCategory() { return PostCategory.normalize(category); }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getUniversity() { return university; }
    public String getDepartment() { return department; }
    public String getCourse() { return course; }
    public String getResourcePath() { return resourcePath; }
    public String getResourceName() { return resourceName; }
    public String getResourceMime() { return resourceMime; }
    public String getCreatedAt() { return createdAt; }
    public Profile getAuthorProfile() { return authorProfile; }

    public boolean isLiked() { return isLiked; }
    public void setLiked(boolean liked) { isLiked = liked; }
    public boolean isSaved() { return isSaved; }
    public void setSaved(boolean saved) { isSaved = saved; }
    public int getLikesCount() { return likesCount; }
    public void setLikesCount(int likesCount) { this.likesCount = likesCount; }
    public int getCommentsCount() { return commentsCount; }
    public void setCommentsCount(int commentsCount) { this.commentsCount = commentsCount; }
}
