package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CartItemDto {
    @SerializedName("restaurant")
    public RestaurantDto restaurant;

    @SerializedName("orderDetails")
    public List<CartOrderDetailDto> orderDetails;

    @SerializedName("totalAmount")
    public Double totalAmount;
}
