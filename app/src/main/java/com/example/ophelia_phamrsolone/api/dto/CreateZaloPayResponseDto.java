package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

/** Response trả về từ POST /api/payments/zalopay/create */
public class CreateZaloPayResponseDto {
    @SerializedName("shippingInfoId")
    public Long shippingInfoId;

    @SerializedName("appTransId")
    public String appTransId;

    @SerializedName("amount")
    public Double amount;

    @SerializedName("zpTransToken")
    public String zpTransToken;

    @SerializedName("orderUrl")
    public String orderUrl;
}
