package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RegisterUserRequestDto {
    @SerializedName("name")
    public String name;

    @SerializedName("role")
    public String role; // "User" or "Owner"

    public RegisterUserRequestDto() {}

    public RegisterUserRequestDto(String name, String role) {
        this.name = name;
        this.role = role;
    }
}
