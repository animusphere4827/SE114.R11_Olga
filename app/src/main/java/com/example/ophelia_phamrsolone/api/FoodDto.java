package com.example.ophelia_phamrsolone.api;

import com.google.gson.annotations.SerializedName;

/** DTO tương ứng với JSON trả về từ GET /foods */
public class FoodDto {
    @SerializedName("id")
    public String id;

    @SerializedName("emoji")
    public String emoji;

    @SerializedName("restaurant")
    public String restaurant;

    @SerializedName("name")
    public String name;

    @SerializedName("price")
    public int price;

    @SerializedName("rating")
    public String rating;

    @SerializedName("image_url")
    public String imageUrl;
}
