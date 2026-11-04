package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class UserInfoDto {
    @SerializedName("name")
    public String name;

    @SerializedName("phoneNumber")
    public String phoneNumber;

    @SerializedName("role")
    public String role; // "User" or "Owner"

    @SerializedName("pfpUrl")
    public String pfpUrl;
}
