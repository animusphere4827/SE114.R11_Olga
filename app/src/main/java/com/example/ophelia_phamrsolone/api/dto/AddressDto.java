package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class AddressDto {
    @SerializedName("name")
    public String name;

    @SerializedName("longitude")
    public Double longitude;

    @SerializedName("latitude")
    public Double latitude;

    public AddressDto() {}

    public AddressDto(String name, Double longitude, Double latitude) {
        this.name = name;
        this.longitude = longitude;
        this.latitude = latitude;
    }
}
