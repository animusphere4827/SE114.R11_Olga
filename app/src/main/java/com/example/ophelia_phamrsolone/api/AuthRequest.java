package com.example.ophelia_phamrsolone.api;

import com.google.gson.annotations.SerializedName;

/** Body gửi lên POST /auth/login */
public class AuthRequest {
    @SerializedName("phone")
    public String phone;

    public AuthRequest(String phone) {
        this.phone = phone;
    }
}
