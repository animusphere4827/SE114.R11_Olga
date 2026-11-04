package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class FoodRatingDto {
    @SerializedName("userName")
    public String userName;

    @SerializedName("userPfp")
    public String userPfp;

    @SerializedName("star")
    public Integer star;

    @SerializedName("comment")
    public String comment;
}
