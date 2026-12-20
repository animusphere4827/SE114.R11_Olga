package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RegisterUserRequestDto {
    @SerializedName("name")
    public String name;

    @SerializedName("role")
    public String role; // "User" or "Owner"

    @SerializedName("phoneNumber")
    public String phoneNumber;

    public RegisterUserRequestDto() {}

    public RegisterUserRequestDto(String name, String role, String phoneNumber) {
        this.name = name;
        this.role = role;
        this.phoneNumber = phoneNumber;
    }
}
