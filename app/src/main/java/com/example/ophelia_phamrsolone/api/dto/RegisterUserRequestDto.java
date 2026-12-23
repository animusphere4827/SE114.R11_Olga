package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RegisterUserRequestDto {
    @SerializedName("name")
    public String name;

    /** "User" (người thuê) hoặc "Owner" (chủ trọ) */
    @SerializedName("role")
    public String role;

    @SerializedName("phoneNumber")
    public String phoneNumber;

    public RegisterUserRequestDto(String name, String phoneNumber) {
        this(name, phoneNumber, "User");
    }

    public RegisterUserRequestDto(String name, String phoneNumber, String role) {
        this.name = name;
        this.role = role;
        this.phoneNumber = phoneNumber;
    }
}
