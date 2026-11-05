package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class DeviceTokenRequestDto {
    @SerializedName("deviceToken")
    public String deviceToken;

    public DeviceTokenRequestDto() {}

    public DeviceTokenRequestDto(String deviceToken) {
        this.deviceToken = deviceToken;
    }
}
