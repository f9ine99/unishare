package com.example.unishare.network;

import com.example.unishare.models.Post;
import com.example.unishare.models.PostCreateRequest;
import com.example.unishare.models.PostUpdateRequest;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface PostService {

    String POST_SELECT = "*,profiles!posts_user_id_fkey(*),likes(user_id),saved_posts(user_id),comments(user_id)";

    @GET("rest/v1/posts?select=*,profiles!posts_user_id_fkey(*),likes(user_id),saved_posts(user_id),comments(user_id)&order=created_at.desc")
    Call<List<Post>> getPosts(@Header("Authorization") String token);

    @GET("rest/v1/posts?select=*,profiles!posts_user_id_fkey(*),likes(user_id),saved_posts(user_id),comments(user_id)&order=created_at.desc")
    Call<List<Post>> getPostsByCategory(
            @Header("Authorization") String token,
            @Query("category") String categoryFilter
    );

    @GET("rest/v1/posts?select=*,profiles!posts_user_id_fkey(*),likes(user_id),saved_posts(user_id),comments(user_id)&order=created_at.desc")
    Call<List<Post>> getMyPosts(
            @Header("Authorization") String token,
            @Query("user_id") String userId
    );

    @GET("rest/v1/posts?select=*,profiles!posts_user_id_fkey(*),likes(user_id),saved_posts!inner(user_id),comments(user_id)&order=created_at.desc")
    Call<List<Post>> getSavedPosts(
            @Header("Authorization") String token,
            @Query("saved_posts.user_id") String userId
    );

    @POST("rest/v1/posts")
    Call<Void> createPost(
            @Header("Authorization") String token,
            @Header("Prefer") String prefer,
            @Body PostCreateRequest post
    );

    @PATCH("rest/v1/posts")
    Call<Void> updatePost(
            @Header("Authorization") String token,
            @Query("id") String idFilter,
            @Header("Prefer") String prefer,
            @Body PostUpdateRequest post
    );
}
