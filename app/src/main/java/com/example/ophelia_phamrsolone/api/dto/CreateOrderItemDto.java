package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class CreateOrderItemDto {
    @SerializedName("foodItemId")
    public Long foodItemId;

    @SerializedName("amount")
    public Integer amount;

    public CreateOrderItemDto() {}

    public CreateOrderItemDto(Long foodItemId, Integer amount) {
        this.foodItemId = foodItemId;
        this.amount = amount;
    }
}
