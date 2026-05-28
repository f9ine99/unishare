package com.example.unishare.network;

import com.example.unishare.models.Comment;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface CommentService {

    @GET("rest/v1/comments?select=*,profiles!comments_user_id_fkey(full_name,username)&order=created_at.asc")
    Call<List<Comment>> getComments(
            @Header("Authorization") String token,
            @Query("post_id") String postIdFilter
    );

    @POST("rest/v1/comments")
    Call<Void> addComment(
            @Header("Authorization") String token,
            @Body Comment comment
    );
}
