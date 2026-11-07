package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

/** Body gửi lên POST /api/payments/zalopay/create */
public class CreateZaloPayRequestDto {
    @SerializedName("shippingInfoId")
    public Long shippingInfoId;

    public CreateZaloPayRequestDto() {}

    public CreateZaloPayRequestDto(Long shippingInfoId) {
        this.shippingInfoId = shippingInfoId;
    }
}
