package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CreateOrderRequestDto {
    @SerializedName("restaurantId")
    public Long restaurantId;

    @SerializedName("shippingInfoDetails")
    public List<CreateOrderItemDto> shippingInfoDetails;

    @SerializedName("paymentMethod")
    public String paymentMethod; // "Cash" or "ZaloPay"

    @SerializedName("address")
    public AddressDto address;

    @SerializedName("userNote")
    public String userNote;

    public CreateOrderRequestDto() {}

    public CreateOrderRequestDto(Long restaurantId, List<CreateOrderItemDto> details, String paymentMethod, AddressDto address, String userNote) {
        this.restaurantId = restaurantId;
        this.shippingInfoDetails = details;
        this.paymentMethod = paymentMethod;
        this.address = address;
        this.userNote = userNote;
    }
}
