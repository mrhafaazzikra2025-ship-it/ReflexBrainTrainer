package com.example.reflexbraintrainer;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ApiResponse {
    @SerializedName("error")
    private boolean error;

    @SerializedName("message")
    private String message;

    @SerializedName("user")
    private User user;

    @SerializedName("scores")
    private List<Score> scores;

    public boolean isError() { return error; }
    public String getMessage() { return message; }
    public User getUser() { return user; }
    public List<Score> getScores() { return scores; }
}