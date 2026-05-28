package com.example.unishare.models;

import com.example.unishare.utils.PostCategory;
import com.google.gson.annotations.SerializedName;

/**
 * Payload for inserting a post into Supabase.
 * Keep this model limited to actual DB columns.
 */
public class PostCreateRequest {
    @SerializedName("user_id")
    private final String userId;
    private final String category;
    private final String title;
    private final String content;
    private final String university;
    private final String department;
    private final String course;

    @SerializedName("resource_path")
    private String resourcePath;
    @SerializedName("resource_name")
    private String resourceName;
    @SerializedName("resource_mime")
    private String resourceMime;

    public PostCreateRequest(String userId, String category, String title, String content,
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
}
