package com.example.unishare.network;

import com.example.unishare.models.Like;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface LikeService {
    @POST("rest/v1/likes")
    Call<Void> likePost(
            @Header("Authorization") String token,
            @Body Like like
    );

    @DELETE("rest/v1/likes")
    Call<Void> unlikePost(
            @Header("Authorization") String token,
            @Query("user_id") String userId,
            @Query("post_id") String postId
    );

    @GET("rest/v1/likes")
    Call<List<Like>> checkLike(
            @Header("Authorization") String token,
            @Query("user_id") String userId,
            @Query("post_id") String postId,
            @Query("select") String select
    );
}
