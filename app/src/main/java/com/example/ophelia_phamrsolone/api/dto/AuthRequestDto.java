package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

/** Body của các route auth/otp, auth/verify và auth/refresh. Trường null không được gửi đi. */
public class AuthRequestDto {
    @SerializedName("phone")
    public String phone;

    @SerializedName("otp")
    public String otp;

    @SerializedName("refreshToken")
    public String refreshToken;

    public static AuthRequestDto otp(String phone, String otp) {
        AuthRequestDto body = new AuthRequestDto();
        body.phone = phone;
        body.otp = otp;
        return body;
    }

    public static AuthRequestDto refresh(String refreshToken) {
        AuthRequestDto body = new AuthRequestDto();
        body.refreshToken = refreshToken;
        return body;
    }
}
