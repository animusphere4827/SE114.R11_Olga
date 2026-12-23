package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class FoodNearbyDto {
    @SerializedName("foodId")
    public Long foodId;

    @SerializedName("name")
    public String name;

    @SerializedName("rating")
    public RatingSummaryDto rating;

    @SerializedName("price")
    public Double price;

    @SerializedName("imgUrl")
    public String imgUrl;

    @SerializedName("soldAmount")
    public Integer soldAmount;

    @SerializedName("restaurantName")
    public String restaurantName;
}
