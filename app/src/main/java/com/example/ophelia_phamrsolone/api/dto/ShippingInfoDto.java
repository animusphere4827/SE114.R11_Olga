package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ShippingInfoDto {
    @SerializedName("id")
    public Long id;

    @SerializedName("orderTime")
    public String orderTime;

    @SerializedName("arrivedTime")
    public String arrivedTime;

    @SerializedName("totalPrice")
    public Double totalPrice;

    @SerializedName("userNote")
    public String userNote;

    @SerializedName("restaurant")
    public RestaurantDto restaurant;

    @SerializedName("status")
    public String status; // "Pending", "Approved", "Delivering", "Delivered", "Completed"

    @SerializedName("paymentMethod")
    public String paymentMethod;

    @SerializedName("paymentStatus")
    public String paymentStatus;

    @SerializedName("address")
    public AddressDto address;

    @SerializedName("shippingInfoDetails")
    public List<CartOrderDetailDto> shippingInfoDetails;

    @SerializedName("user")
    public UserInfoDto user;
}
