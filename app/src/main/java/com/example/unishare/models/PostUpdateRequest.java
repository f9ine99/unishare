package com.example.unishare.models;

import com.example.unishare.utils.PostCategory;
import com.google.gson.annotations.SerializedName;

/** Payload for PATCH updates — only real posts table columns. */
public class PostUpdateRequest {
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

    public PostUpdateRequest(String category, String title, String content,
                             String university, String department, String course) {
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
