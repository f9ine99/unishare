package com.example.unishare.network;

import com.example.unishare.models.SavedPost;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface SaveService {

    @POST("rest/v1/saved_posts")
    Call<Void> savePost(
            @Header("Authorization") String token,
            @Body SavedPost savedPost
    );

    @DELETE("rest/v1/saved_posts")
    Call<Void> unsavePost(
            @Header("Authorization") String token,
            @Query("user_id") String userId,
            @Query("post_id") String postId
    );
}
