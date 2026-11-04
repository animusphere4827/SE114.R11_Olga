package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RestaurantDto {
    @SerializedName("id")
    public Long id;

    @SerializedName("name")
    public String name;

    @SerializedName("cldnrUrl")
    public String cldnrUrl;

    @SerializedName("address")
    public AddressDto address;
}
