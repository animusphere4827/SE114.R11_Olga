package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

/** Phiên đăng nhập do backend trả về sau khi đăng nhập, đăng ký hoặc làm mới. */
public class AuthSessionDto {
    @SerializedName("accessToken")
    public String accessToken;

    @SerializedName("refreshToken")
    public String refreshToken;

    /** Thời điểm access token hết hạn, tính bằng giây (Unix). */
    @SerializedName("expiresAt")
    public long expiresAt;
}
