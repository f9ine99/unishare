package com.example.unishare.network;

import com.example.unishare.models.Profile;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface ProfileService {
    @POST("rest/v1/profiles")
    Call<Void> createProfile(
            @Header("Authorization") String token,
            @Body Profile profile
    );

    @POST("rest/v1/profiles")
    Call<Void> upsertProfile(
            @Header("Authorization") String token,
            @Header("Prefer") String prefer,
            @Body Profile profile
    );

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfile(
            @Header("Authorization") String token,
            @Query("id") String userId,
            @Query("select") String select
    );
}
