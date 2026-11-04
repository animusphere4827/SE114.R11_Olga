package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class CartOrderDetailDto {
    @SerializedName("foodItem")
    public FoodItemDetailDto foodItem;

    @SerializedName("amount")
    public Integer amount;
}
