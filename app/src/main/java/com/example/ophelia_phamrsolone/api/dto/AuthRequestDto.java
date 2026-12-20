package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

/** Body của các route auth/signup, auth/login và auth/refresh. Trường null không được gửi đi. */
public class AuthRequestDto {
    @SerializedName("email")
    public String email;

    @SerializedName("password")
    public String password;

    @SerializedName("refreshToken")
    public String refreshToken;

    public static AuthRequestDto credentials(String email, String password) {
        AuthRequestDto body = new AuthRequestDto();
        body.email = email;
        body.password = password;
        return body;
    }

    public static AuthRequestDto refresh(String refreshToken) {
        AuthRequestDto body = new AuthRequestDto();
        body.refreshToken = refreshToken;
        return body;
    }
}
