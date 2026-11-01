package com.example.ophelia_phamrsolone.api;

import com.google.gson.annotations.SerializedName;

/** Phản hồi từ POST /auth/login */
public class AuthResponse {
    @SerializedName("success")
    public boolean success;

    @SerializedName("token")
    public String token;

    @SerializedName("message")
    public String message;
}
