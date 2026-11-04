package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class FoodItemDetailDto {
    @SerializedName("id")
    public Long id;

    @SerializedName("foodName")
    public String foodName;

    @SerializedName("description")
    public String description;

    @SerializedName("soldAmount")
    public Integer soldAmount;

    @SerializedName("available")
    public Boolean available;

    @SerializedName("price")
    public Double price;

    @SerializedName("foodCategory")
    public FoodCategoryDto foodCategory;

    @SerializedName("restaurant")
    public RestaurantDto restaurant;

    @SerializedName("cldnrUrl")
    public String cldnrUrl;
}
