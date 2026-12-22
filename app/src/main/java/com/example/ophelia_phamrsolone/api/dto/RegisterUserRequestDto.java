package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RegisterUserRequestDto {
    @SerializedName("name")
    public String name;

    @SerializedName("role")
    public final String role = "User";

    @SerializedName("phoneNumber")
    public String phoneNumber;

    public RegisterUserRequestDto(String name, String phoneNumber) {
        this.name = name;
        this.phoneNumber = phoneNumber;
    }
}
