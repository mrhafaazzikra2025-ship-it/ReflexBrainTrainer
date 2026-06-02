package com.example.reflexbraintrainer;

import com.google.gson.annotations.SerializedName;

public class Score {
    @SerializedName("id")
    private int id;

    @SerializedName("user_id")
    private int userId;

    @SerializedName("reaction_time")
    private int reactionTime;

    @SerializedName("game_mode")
    private int gameMode; // 0 = Normal, 1 = Streak

    @SerializedName("created_at")
    private String createdAt;

    public Score(int id, int userId, int reactionTime, int gameMode, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.reactionTime = reactionTime;
        this.gameMode = gameMode;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public int getReactionTime() { return reactionTime; }
    public int getGameMode() { return gameMode; }
    public String getCreatedAt() { return createdAt; }
}
