package com.example.reflexbraintrainer;

import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface BaseApiService {

    @FormUrlEncoded
    @POST("register.php")
    Call<ApiResponse> registerUser(
            @Field("username") String username,
            @Field("password") String password
    );

    @FormUrlEncoded
    @POST("login.php")
    Call<ApiResponse> loginUser(
            @Field("username") String username,
            @Field("password") String password
    );

    @FormUrlEncoded
    @POST("add_score.php")
    Call<ApiResponse> submitScore(
            @Field("user_id") int userId,
            @Field("reaction_time") int reactionTime,
            @Field("game_mode") int gameMode // New parameter field
    );

    @GET("get_scores.php")
    Call<ApiResponse> getUserScores(
            @Query("user_id") int userId,
            @Query("game_mode") int gameMode // New query field
    );

    @FormUrlEncoded
    @POST("delete_score.php")
    Call<ApiResponse> deleteScore(
            @Field("score_id") int scoreId,
            @Field("user_id") int userId
    );
}